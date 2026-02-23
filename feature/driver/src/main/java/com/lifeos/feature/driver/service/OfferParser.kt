package com.lifeos.feature.driver.service

import android.util.Log
import com.lifeos.core.common.model.TripOffer
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parser for Uber Driver offer text (Chilean/Spanish format)
 * @version 5.2
 *
 * SELF-DETECTION actualizada para el nuevo overlay sin botones.
 * Textos únicos del overlay nuevo:
 *   "RECHAZAR:"  → badge (con dos puntos, Uber usa "Rechazar" sin ellos)
 *   "ACEPTAR:"   → badge (con dos puntos)
 *   "Neto:"      → label ganancia líquida
 *   "/h"         → sufijo por hora (Uber nunca lo muestra en ofertas)
 *   "/km"        → sufijo por km   (Uber nunca lo muestra en ofertas)
 *   "OCR"        → status indicator
 */
@Singleton
class OfferParser @Inject constructor() {

    companion object {
        private const val TAG = "OfferParser"

        private val PRICE_REGEX_PRIMARY = Regex("""[${'$'}S]\s*(\d{1,3}(?:[., ]\d{3})+)""", RegexOption.IGNORE_CASE)
        private val PRICE_REGEX_SECONDARY = Regex("""(\d{1,3}(?:[., ]\d{3})+)\s*(?:CLP|pesos)""", RegexOption.IGNORE_CASE)
        private val PRICE_REGEX_TERTIARY = Regex("""(?:[${'$'}]|CLP)\s*(\d{4,6})(?!\s*km|\s*min)""", RegexOption.IGNORE_CASE)
        private val BONUS_REGEX = Regex("""\+\s*(\d{1,3}(?:[., ]\d{3})*(?:[.,]\d{2})?)\s*CLP""", RegexOption.IGNORE_CASE)
        private val PRICE_PATTERNS = listOf(PRICE_REGEX_PRIMARY, PRICE_REGEX_SECONDARY, PRICE_REGEX_TERTIARY)

        private val DISTANCE_REGEX = Regex("""(\d+[.,]?\d*)\s*(?:km|kms|kilómetros?)""", RegexOption.IGNORE_CASE)
        private val TIME_REGEX = Regex("""(\d+)\s*(?:min|minutos?)""", RegexOption.IGNORE_CASE)
        private val PICKUP_TIME_PATTERN = Regex("""A\s+(\d+)\s*min""", RegexOption.IGNORE_CASE)
        private val TRIP_TIME_PATTERN = Regex("""(?:Viaje|Viaje\s+de)\s+(\d+)\s*min""", RegexOption.IGNORE_CASE)
        private val TRIP_DISTANCE_PATTERN = Regex("""(?:Viaje|Viaje\s+de|Viaje:)\s+(?:\d+\s+min\s+)?\((\d+[.,]?\d*)\s*km\)""", RegexOption.IGNORE_CASE)
        private val PICKUP_DISTANCE_PATTERN = Regex("""(?:Pickup|A)\s+(?:\d+\s+min\s+)?\((\d+[.,]?\d*)\s*km\)""", RegexOption.IGNORE_CASE)

        private val OFFER_KEYWORDS = listOf(
            "UberX", "Uber", "Comfort", "Flash", "Green", "XL", "Black",
            "Priority", "Exclusivo", "Exclusive", "VIP",
            "Aceptar", "Rechazar", "Accept", "Decline", "Emparejar",
            "Pagado con tarjeta", "Pago en efectivo", "Tarjeta de crédito",
            "Documento de identidad", "Identidad digital"
        )
        private val OFFER_KEYWORDS_FUZZY = listOf(
            Regex("""Ub[ae]r""", RegexOption.IGNORE_CASE),
            Regex("""Acer?pt?ar""", RegexOption.IGNORE_CASE),
            Regex("""Rech[ae]z?ar""", RegexOption.IGNORE_CASE)
        )
        private val EXCLUSION_KEYWORDS = listOf(
            "Historial", "History", "Buscando", "Searching", "Buscando viajes",
            "En camino", "On the way", "Llegaste", "You arrived",
            "Finalizar", "End trip", "Calificar", "Rate",
            "Ayuda", "Help", "Configuración", "Settings", "Perfil", "Profile",
            "Ganancias totales", "Total earnings",
            "ya no está disponible", "no está disponible",
            "not available", "expired", "expirada",
            "solicitud ya no", "Esta solicitud"
        )

        /**
         * Textos exclusivos del overlay — 1 match = self-detection, rechazar.
         *
         * Los más robustos son "/h" y "/km" porque Uber JAMÁS los muestra
         * en su interfaz de ofertas al conductor.
         *
         * "RECHAZAR:" y "ACEPTAR:" tienen dos puntos que Uber nunca usa.
         * "Neto:" no aparece en ninguna pantalla de Uber.
         */
        private val SELF_OVERLAY_UNIQUE_TEXTS = listOf(
            "RECHAZAR:",
            "ACEPTAR:",
            "Neto:",
            "/h",
            "/km",
            "OCR"
        )

        private const val MIN_PRICE_CLP = 1500
        private const val MAX_PRICE_CLP = 150000
        private const val MIN_DISTANCE_KM = 0.1
        private const val MAX_DISTANCE_KM = 200.0
        private const val MIN_TIME_MINUTES = 1
        private const val MAX_TIME_MINUTES = 600
        private const val MIN_CONFIDENCE = 0.60
    }

    /** Capa 0: flag runtime. OverlayService lo controla. @Volatile = thread-safe. */
    @Volatile
    var isOverlayCurrentlyVisible: Boolean = false

    fun parseOffer(rawText: String): TripOffer? {
        val text = preprocessText(rawText)
        if (!isOfferText(text)) return null

        val price = extractPriceWithConfidence(text) ?: return null
        if (price.confidence < MIN_CONFIDENCE) return null

        val distances = extractDistances(text)
        val times = extractTimes(text)
        if (distances.isEmpty() && times.isEmpty()) return null

        val metrics = assignMetrics(distances, times)
        val offer = TripOffer(
            pickupDistanceKm = metrics.pickupKm,
            tripDistanceKm = metrics.tripKm,
            totalDistanceKm = metrics.pickupKm + metrics.tripKm,
            estimatedTimeMinutes = metrics.totalMin,
            grossPrice = price.value,
            rawText = rawText
        )
        val v = validateOffer(offer)
        if (!v.isValid) { Log.w(TAG, "🚫 ${v.reason}"); return null }

        Log.i(TAG, "✅ ${offer.grossPrice} CLP | ${offer.totalDistanceKm}km | ${offer.estimatedTimeMinutes}min")
        return offer
    }

    private fun preprocessText(raw: String): String = raw
        .lines().map { it.trim() }.filter { it.isNotEmpty() }
        .joinToString(" | ").replace(Regex("\\s+"), " ").trim()

    fun isOfferText(text: String): Boolean {
        // CAPA 0 — runtime flag
        if (isOverlayCurrentlyVisible) { Log.d(TAG, "🚫 Flag blocked"); return false }

        if (!PRICE_PATTERNS.any { it.containsMatchIn(text) }) return false
        if (!text.contains("km", ignoreCase = true) && !text.contains("min", ignoreCase = true)) return false

        // CAPA 1 — textos únicos del overlay
        // Nota: case-sensitive para "/h" y "/km" para evitar falsos positivos
        // con palabras como "khm" en nombres de lugares
        val selfMatch = SELF_OVERLAY_UNIQUE_TEXTS.firstOrNull { unique ->
            when (unique) {
                "/h", "/km" -> text.contains(unique, ignoreCase = false)
                else -> text.contains(unique, ignoreCase = false)
            }
        }
        if (selfMatch != null) { Log.d(TAG, "🚫 Self-overlay: '$selfMatch'"); return false }

        val hasKeyword = OFFER_KEYWORDS.any { text.contains(it, ignoreCase = true) }
                || OFFER_KEYWORDS_FUZZY.any { it.containsMatchIn(text) }
        if (!hasKeyword && !PRICE_REGEX_PRIMARY.containsMatchIn(text)) {
            Log.d(TAG, "🚫 No keyword"); return false
        }
        if (EXCLUSION_KEYWORDS.any { text.contains(it, ignoreCase = true) }) {
            Log.d(TAG, "🚫 Excluded"); return false
        }
        return true
    }

    private fun extractPriceWithConfidence(text: String): ExtractionResult<Int>? {
        for ((i, p) in PRICE_PATTERNS.withIndex()) {
            p.find(text)?.let { m ->
                val price = m.groupValues[1].replace(Regex("[^0-9]"), "").toIntOrNull() ?: return@let
                if (price !in MIN_PRICE_CLP..MAX_PRICE_CLP) return@let
                val base = when (i) { 0 -> 0.95; 1 -> 0.88; else -> 0.72 }
                val ctx = if (text.contains("CLP", ignoreCase = true) || text.contains("$")) 0.05 else 0.0
                val bonus = BONUS_REGEX.find(text)?.groupValues?.get(1)
                    ?.replace(Regex("[^0-9]"), "")?.toIntOrNull()?.takeIf { it in 1..50000 } ?: 0
                val total = price + bonus
                if (total !in MIN_PRICE_CLP..MAX_PRICE_CLP) return@let
                return ExtractionResult(total, (base + ctx).coerceAtMost(1.0))
            }
        }
        return null
    }

    private fun extractDistances(text: String): List<DistanceResult> {
        val r = mutableListOf<DistanceResult>()
        PICKUP_DISTANCE_PATTERN.findAll(text).forEach { m -> pd(m.groupValues[1])?.let { r.add(DistanceResult(it, true, 0.95)) } }
        TRIP_DISTANCE_PATTERN.findAll(text).forEach { m -> pd(m.groupValues[1])?.let { r.add(DistanceResult(it, false, 0.95)) } }
        if (r.isEmpty()) DISTANCE_REGEX.findAll(text).forEach { m -> pd(m.groupValues[1])?.let { r.add(DistanceResult(it, null, 0.75)) } }
        return r.distinctBy { Pair(it.isPickup, it.km) }
    }

    private fun extractTimes(text: String): List<TimeResult> {
        val r = mutableListOf<TimeResult>()
        PICKUP_TIME_PATTERN.findAll(text).forEach { m -> m.groupValues[1].toIntOrNull()?.takeIf { it in MIN_TIME_MINUTES..MAX_TIME_MINUTES }?.let { r.add(TimeResult(it, true, 0.95)) } }
        TRIP_TIME_PATTERN.findAll(text).forEach { m -> m.groupValues[1].toIntOrNull()?.takeIf { it in MIN_TIME_MINUTES..MAX_TIME_MINUTES }?.let { r.add(TimeResult(it, false, 0.95)) } }
        if (r.isEmpty()) TIME_REGEX.findAll(text).forEach { m -> m.groupValues[1].toIntOrNull()?.takeIf { it in MIN_TIME_MINUTES..MAX_TIME_MINUTES }?.let { r.add(TimeResult(it, null, 0.75)) } }
        return r.distinctBy { Pair(it.isPickup, it.minutes) }
    }

    private fun assignMetrics(distances: List<DistanceResult>, times: List<TimeResult>): AssignedMetrics {
        var pkm = 0.0; var tkm = 0.0; var pmin = 0; var tmin = 0
        when {
            distances.size >= 2 -> {
                val p = distances.firstOrNull { it.isPickup == true }
                val t = distances.firstOrNull { it.isPickup == false }
                if (p != null && t != null) { pkm = p.km; tkm = t.km }
                else { val s = distances.sortedBy { it.km }; pkm = s[0].km; tkm = s[1].km }
            }
            distances.size == 1 -> if (distances[0].isPickup == true) pkm = distances[0].km else tkm = distances[0].km
        }
        when {
            times.size >= 2 -> {
                val p = times.firstOrNull { it.isPickup == true }
                val t = times.firstOrNull { it.isPickup == false }
                if (p != null && t != null) { pmin = p.minutes; tmin = t.minutes }
                else { pmin = times[0].minutes; tmin = times[1].minutes }
            }
            times.size == 1 -> if (times[0].isPickup == true) pmin = times[0].minutes else tmin = times[0].minutes
        }
        return AssignedMetrics(pkm, tkm, pmin + tmin)
    }

    private fun pd(s: String): Double? =
        s.replace(",", ".").toDoubleOrNull()?.takeIf { it in MIN_DISTANCE_KM..MAX_DISTANCE_KM }

    private fun validateOffer(o: TripOffer): ValidationResult {
        if (o.grossPrice !in MIN_PRICE_CLP..MAX_PRICE_CLP) return ValidationResult(false, "Price: ${o.grossPrice}")
        if (o.totalDistanceKm < MIN_DISTANCE_KM || o.totalDistanceKm > MAX_DISTANCE_KM) return ValidationResult(false, "Dist: ${o.totalDistanceKm}")
        if (o.estimatedTimeMinutes > MAX_TIME_MINUTES) return ValidationResult(false, "Time: ${o.estimatedTimeMinutes}")
        val ppk = o.grossPrice.toDouble() / o.totalDistanceKm
        if (ppk < 100 || ppk > 10000) return ValidationResult(false, "Price/km: $ppk")
        if (o.estimatedTimeMinutes > 0) {
            val spd = (o.totalDistanceKm / o.estimatedTimeMinutes) * 60
            if (spd < 5 || spd > 120) return ValidationResult(false, "Speed: $spd")
        }
        return ValidationResult(true, "ok")
    }

    fun parseFromNodes(nodeTexts: List<String>): TripOffer? = parseOffer(nodeTexts.joinToString(" | "))

    private data class ExtractionResult<T>(val value: T, val confidence: Double)
    private data class DistanceResult(val km: Double, val isPickup: Boolean?, val confidence: Double)
    private data class TimeResult(val minutes: Int, val isPickup: Boolean?, val confidence: Double)
    private data class AssignedMetrics(val pickupKm: Double, val tripKm: Double, val totalMin: Int)
    private data class ValidationResult(val isValid: Boolean, val reason: String)
}