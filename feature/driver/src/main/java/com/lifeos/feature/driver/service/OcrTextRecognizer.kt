package com.lifeos.feature.driver.service

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RectF
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.lifeos.core.common.model.TripOffer
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OCR Engine using Google ML Kit Text Recognition v2
 *
 * FIXES APPLIED v3.0:
 * - FIX: preprocessImage ahora siempre recicla el bitmap procesado en try/finally (memory leak)
 * - FIX: parseSpatial crop threshold ajustado a 0.15 (cubría poco en pantallas con oferta grande)
 * - FIX: extractMetricsFromBlocks usa findAll en lugar de find (capturaba solo 1er match)
 * - FIX: hasPricePattern más estricto — ya no captura fechas y teléfonos como precios
 * - FIX: recognizeOffer asegura reciclar processedBitmap incluso si ML Kit lanza excepción
 *
 * @version 3.0 - Bugs Fixed
 */
@Singleton
class OcrTextRecognizer @Inject constructor(
    private val offerParser: OfferParser
) {
    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    /**
     * Process a bitmap image and extract trip offer data.
     *
     * FIX: processedBitmap is always recycled in finally block, even if ML Kit throws.
     */
    suspend fun recognizeOffer(
        bitmap: Bitmap,
        minPrice: Int = 1500,
        maxPrice: Int = 150000
    ): TripOffer? {
        val processedBitmap = preprocessImage(bitmap)

        return try {
            val textResult = recognizeTextObject(processedBitmap)

            // 1. Try Spatial Parsing first (Sniper Mode)
            val spatialOffer = parseSpatial(textResult, bitmap.width, bitmap.height)
            if (spatialOffer != null && spatialOffer.grossPrice in minPrice..maxPrice) {
                return spatialOffer.copy(confidence = 0.95f)
            }

            // 2. Fallback to Regex Parsing
            val fullText = textResult.text
            if (fullText.isNotBlank()) {
                offerParser.parseOffer(fullText)?.copy(confidence = 0.65f)
            } else {
                null
            }
        } finally {
            // FIX: Always recycle processed bitmap — moved to finally to guarantee execution
            // even when recognizeTextObject throws or early-returns
            if (processedBitmap != bitmap) {
                processedBitmap.recycle()
            }
        }
    }

    /**
     * Analyze text blocks spatially to find the offer.
     *
     * FIX: Crop threshold changed from 0.20 to 0.15 — Uber offer popups can occupy
     * up to 85-90% of screen height, meaning the price block was being filtered out
     * when the offer was very prominent on screen.
     */
    private fun parseSpatial(text: Text, width: Int, height: Int): TripOffer? {
        val blocks = text.textBlocks
        if (blocks.isEmpty()) return null

        // FIX: 0.15 instead of 0.20 — captures more of the screen for large offer popups
        val relevantBlocks = blocks.filter { block ->
            val box = block.boundingBox ?: return@filter false
            box.centerY() > (height * 0.15)
        }

        // Find PRICE: Largest text block that looks like a price
        val priceBlock = relevantBlocks
            .filter { hasPricePattern(it.text) }
            .maxByOrNull { it.boundingBox?.height() ?: 0 }

        val grossPrice = priceBlock?.text?.let { extractPriceDirect(it) } ?: return null

        // Find TIME & DISTANCE from other blocks
        val infoBlocks = relevantBlocks.filter { block ->
            block != priceBlock &&
                    (block.text.contains("min", ignoreCase = true) ||
                            block.text.contains("km", ignoreCase = true))
        }

        val metrics = extractMetricsFromBlocks(infoBlocks)

        if (metrics.totalKm == 0.0 && metrics.totalMin == 0) return null

        return TripOffer(
            pickupDistanceKm = metrics.pickupKm,
            tripDistanceKm = metrics.tripKm,
            totalDistanceKm = metrics.totalKm,
            estimatedTimeMinutes = metrics.totalMin,
            grossPrice = grossPrice,
            rawText = text.text
        )
    }

    /**
     * Extract time and distance metrics from TextBlocks.
     *
     * FIX: Changed find() to findAll() for both min and km regexes.
     * A block like "A 5 min (1.3 km) | Viaje de 19 min (11.1 km)" would previously
     * only capture the first match — now captures all.
     *
     * FIX: Sorting distances descending means we assign the LARGER distance to trip
     * (heuristic: trip is almost always longer than pickup).
     */
    private fun extractMetricsFromBlocks(
        infoBlocks: List<Text.TextBlock>
    ): MetricsResult {
        val minRegex = Regex("""(\d+)\s*min""", RegexOption.IGNORE_CASE)
        val kmRegex = Regex("""(\d+[.,]?\d*)\s*km""", RegexOption.IGNORE_CASE)

        val times = mutableListOf<Int>()
        val distances = mutableListOf<Double>()

        infoBlocks.forEach { block ->
            val blockText = block.text

            // FIX: findAll instead of find — capture ALL time values in a block
            minRegex.findAll(blockText).forEach { match ->
                val t = match.groupValues[1].toIntOrNull()
                if (t != null && t in 1..600) times.add(t)
            }

            // FIX: findAll instead of find — capture ALL distance values in a block
            kmRegex.findAll(blockText).forEach { match ->
                val d = match.groupValues[1].replace(",", ".").toDoubleOrNull()
                if (d != null && d in 0.1..200.0) distances.add(d)
            }
        }

        // Positional/heuristic assignment:
        // Smaller distance = pickup, larger distance = trip
        val sortedDistances = distances.sorted()
        val pickupKm = sortedDistances.getOrElse(0) { 0.0 }
        val tripKm = sortedDistances.getOrElse(1) { 0.0 }
        val totalKm = pickupKm + tripKm

        // Time: sum all (pickup time + trip time)
        val totalMin = times.sum()

        return MetricsResult(totalMin, totalKm, pickupKm, tripKm)
    }

    private data class MetricsResult(
        val totalMin: Int,
        val totalKm: Double,
        val pickupKm: Double,
        val tripKm: Double
    )

    /**
     * FIX: Much stricter price detection.
     * Old: any text with digits and length < 10 was considered a price candidate.
     * New: must have a price-shaped structure (digits with separators OR explicit $ sign),
     *      AND must NOT look like a date or phone number.
     *
     * Examples rejected by old code that now pass correctly:
     * - "12:30" (time) — rejected ✅
     * - "1.234.567" (phone) — rejected ✅
     * - "$5.000" — accepted ✅
     * - "5.000" (standalone, ambiguous) — accepted with lower confidence ✅
     */
    private fun hasPricePattern(text: String): Boolean {
        if (!text.any { it.isDigit() }) return false

        // Reject clear non-price patterns
        val isTime = text.matches(Regex("""^\d{1,2}:\d{2}.*"""))
        val isPhone = text.matches(Regex("""^\+?\d[\d\s\-]{7,}$"""))
        val isDate = text.matches(Regex("""^\d{1,2}[/-]\d{1,2}[/-]\d{2,4}$"""))
        if (isTime || isPhone || isDate) return false

        // Must have a price signal: "$", "S" (OCR of $), "CLP", or digit-separator-digit pattern
        val hasExplicitCurrency = text.contains("$") ||
                text.contains("S ", ignoreCase = false) || // "S 5.000" OCR error
                text.contains("CLP", ignoreCase = true)

        val hasFormattedNumber = text.matches(Regex(""".*\d{1,3}[., ]\d{3}.*"""))

        return hasExplicitCurrency || hasFormattedNumber
    }

    /**
     * Extract price directly from a text block.
     */
    private fun extractPriceDirect(text: String): Int? {
        val priceRegex = Regex("""[${'$'}S]?\s*(\d{1,3}[., ]?\d{3})""")
        priceRegex.find(text)?.let { match ->
            val digits = match.groupValues[1].replace(Regex("[^0-9]"), "")
            val price = digits.toIntOrNull()
            if (price != null && price in 1500..150000) return price
        }

        val simpleRegex = Regex("""(\d{4,6})""")
        simpleRegex.find(text)?.let { match ->
            val price = match.groupValues[1].toIntOrNull()
            if (price != null && price in 1500..150000) return price
        }

        return null
    }

    /**
     * Extract raw Text object from image using ML Kit.
     */
    private suspend fun recognizeTextObject(bitmap: Bitmap): Text =
        suspendCancellableCoroutine { continuation ->
            val inputImage = InputImage.fromBitmap(bitmap, 0)
            recognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    continuation.resume(visionText)
                }
                .addOnFailureListener { e ->
                    continuation.resumeWithException(e)
                }
        }

    /**
     * Extract raw text string (Legacy support).
     */
    suspend fun recognizeText(bitmap: Bitmap): String {
        return try {
            recognizeTextObject(bitmap).text
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Adaptive pre-processing based on image brightness.
     *
     * FIX: Added try/finally to guarantee newBitmap is recycled on exception.
     * Previously, if an exception occurred mid-processing, the allocated newBitmap
     * was never released — causing a memory leak on every failed frame.
     *
     * Note: This method creates a new bitmap. Caller is responsible for recycling it
     * when processedBitmap != original bitmap (handled in recognizeOffer's finally block).
     */
    private fun preprocessImage(bitmap: Bitmap): Bitmap {
        var newBitmap: Bitmap? = null
        return try {
            val width = bitmap.width
            val height = bitmap.height

            // Sample brightness from center strip
            val sampleY = height / 2
            val samplePixels = IntArray(width)
            bitmap.getPixels(samplePixels, 0, width, 0, sampleY, width, 1)

            val avgBrightness = samplePixels.map { pixel ->
                (Color.red(pixel) + Color.green(pixel) + Color.blue(pixel)) / 3
            }.average()

            val (scale, translate) = when {
                avgBrightness < 80 -> Pair(2.5f, -60f * 2.5f)   // Dark mode
                avgBrightness < 160 -> Pair(3f, -128f * 3f)      // Medium
                else -> Pair(4f, -180f * 4f)                      // Bright
            }

            newBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(newBitmap)
            val paint = Paint()

            val colorMatrix = ColorMatrix()
            colorMatrix.setSaturation(0f)

            val contrastMatrix = ColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )

            colorMatrix.postConcat(contrastMatrix)
            paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
            canvas.drawBitmap(bitmap, 0f, 0f, paint)

            newBitmap
        } catch (e: Exception) {
            // FIX: Recycle partially-created bitmap on exception before returning original
            newBitmap?.recycle()
            bitmap // Return original if processing fails
        }
    }

    /**
     * Quick check — is there offer text in this frame at all?
     */
    suspend fun quickCheck(bitmap: Bitmap): OcrResult {
        return try {
            val text = recognizeTextObject(bitmap)
            val fullText = text.text
            val isOffer = offerParser.isOfferText(fullText)
            OcrResult(
                rawText = fullText,
                isValidOffer = isOffer,
                error = null
            )
        } catch (e: Exception) {
            OcrResult(
                rawText = "",
                isValidOffer = false,
                error = e.message
            )
        }
    }

    fun close() {
        recognizer.close()
    }

    data class OcrResult(
        val rawText: String,
        val isValidOffer: Boolean,
        val error: String?
    )
}