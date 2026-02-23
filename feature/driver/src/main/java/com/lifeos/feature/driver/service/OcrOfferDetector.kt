package com.lifeos.feature.driver.service

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.util.Log
import com.lifeos.feature.driver.data.DriverSettingsDataStore
import com.lifeos.feature.driver.data.repository.TripRepository
import com.lifeos.core.common.model.TripOffer
import com.lifeos.feature.driver.domain.usecase.CalculateProfitabilityUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OCR-based Uber Offer Detection Service — 100% OFFLINE (sin IA)
 *
 * Usa exclusivamente Google ML Kit (on-device) para OCR.
 * Sin llamadas a APIs externas, sin internet requerido.
 *
 * FLUJO:
 * 1. Captura pantalla cada SCAN_INTERVAL_MS
 * 2. Quick check ML Kit (¿hay texto de oferta?)
 * 3. OCR completo ML Kit → OfferParser → TripOffer
 * 4. Validación + deduplicación
 * 5. Calcular rentabilidad → emitir overlay
 *
 * @version 3.1 - Offline Only (IA removida)
 */
@Singleton
class OcrOfferDetector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ocrRecognizer: OcrTextRecognizer,
    private val screenCaptureHelper: ScreenCaptureHelper,
    private val settingsDataStore: DriverSettingsDataStore,
    private val tripRepository: TripRepository,
    private val calculateProfitability: CalculateProfitabilityUseCase
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var detectionJob: Job? = null

    private val _isActive = MutableStateFlow(false)
    val isActive = _isActive.asStateFlow()

    private val _offerFlow = MutableSharedFlow<DetectedOffer>(replay = 1)
    val offerFlow = _offerFlow.asSharedFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError = _lastError.asStateFlow()

    @Volatile
    private var cachedSettings: com.lifeos.feature.driver.domain.model.DriverSettings? = null

    // Telemetry
    private var _successfulDetections = 0
    private var _failedDetections = 0
    private var _duplicatesFiltered = 0
    private var _falsePositivesBlocked = 0

    companion object {
        private const val TAG = "OcrOfferDetector"

        const val SCAN_INTERVAL_MS = 1500L
        const val ML_KIT_TIMEOUT_MS = 3000L
        const val DUPLICATE_THRESHOLD_MS = 5000L

        private const val PRICE_TOLERANCE_CLP = 200
        private const val DISTANCE_TOLERANCE_KM_X10 = 3
        private const val TIME_TOLERANCE_MIN = 2

        const val MIN_PRICE_CLP = 1500
        const val MAX_PRICE_CLP = 150000
        const val MIN_DISTANCE_KM = 0.1
        const val MAX_DISTANCE_KM = 200.0
        const val MAX_TIME_MINUTES = 600

        const val REQUEST_CODE_MEDIA_PROJECTION = 1001
    }

    fun getMediaProjectionIntent(): Intent {
        val projectionManager =
            context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return projectionManager.createScreenCaptureIntent()
    }

    fun initializeWithProjection(resultCode: Int, data: Intent) {
        try {
            val projectionManager =
                context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, data)

            if (projection != null) {
                screenCaptureHelper.initialize(projection)
                _lastError.value = null
                Log.i(TAG, "✅ MediaProjection inicializado")
            } else {
                val error = "MediaProjection es null - permiso denegado"
                _lastError.value = error
                Log.e(TAG, "❌ $error")
            }
        } catch (e: Exception) {
            val error = "Error inicializando MediaProjection: ${e.message}"
            _lastError.value = error
            Log.e(TAG, "❌ $error", e)
        }
    }

    fun startDetection() {
        if (!screenCaptureHelper.isActive()) {
            _lastError.value = "ScreenCapture no inicializado. Solicita permiso primero."
            Log.w(TAG, "⚠️ No se puede iniciar - ScreenCapture inactivo")
            return
        }

        if (_isActive.value) {
            Log.w(TAG, "⚠️ Detección ya activa")
            return
        }

        _isActive.value = true
        _lastError.value = null

        _successfulDetections = 0
        _failedDetections = 0
        _duplicatesFiltered = 0
        _falsePositivesBlocked = 0

        // Pre-cargar settings y mantener caché actualizado
        scope.launch {
            cachedSettings = settingsDataStore.settings.first()
            settingsDataStore.settings.collect { newSettings ->
                cachedSettings = newSettings
                Log.d(TAG, "⚙️ Settings actualizados en caché")
            }
        }

        Log.i(TAG, "🚀 Iniciando detección OFFLINE (solo ML Kit)")

        detectionJob = scope.launch {
            flow {
                while (isActive) {
                    val bitmap = withTimeoutOrNull(2000L) {
                        screenCaptureHelper.captureRelevantScreenArea()
                    }

                    if (bitmap != null) {
                        emit(bitmap)
                    } else {
                        Log.w(TAG, "⚠️ Captura de pantalla nula o timeout")
                    }

                    delay(SCAN_INTERVAL_MS)
                }
            }
                .conflate()
                .collect { bitmap ->
                    try {
                        processFrame(bitmap)
                    } catch (e: Exception) {
                        _failedDetections++
                        _lastError.value = "Error procesando frame: ${e.message}"
                        Log.e(TAG, "❌ Error en frame", e)
                    } finally {
                        bitmap.recycle()
                    }
                }
        }
    }

    /**
     * Procesamiento de frame 100% offline:
     * Quick check → OCR completo → validar → deduplicar → emitir
     */
    private suspend fun processFrame(bitmap: android.graphics.Bitmap) {
        // PASO 1: Quick check rápido (¿hay texto de oferta en pantalla?)
        val quickCheck = withTimeoutOrNull(ML_KIT_TIMEOUT_MS) {
            ocrRecognizer.quickCheck(bitmap)
        }

        if (quickCheck?.isValidOffer != true) return

        Log.d(TAG, "⚡ Quick check OK - procesando oferta")

        // PASO 2: OCR completo con ML Kit (offline, on-device)
        val settings = cachedSettings
        val offer = withTimeoutOrNull(ML_KIT_TIMEOUT_MS) {
            ocrRecognizer.recognizeOffer(
                bitmap,
                minPrice = settings?.minAcceptablePrice ?: MIN_PRICE_CLP,
                maxPrice = settings?.maxAcceptablePrice ?: MAX_PRICE_CLP
            )
        }

        if (offer == null) {
            Log.d(TAG, "OCR no extrajo oferta del frame")
            return
        }

        // PASO 3: Validación de sanidad
        val validation = validateOffer(offer)
        if (!validation.isValid) {
            _falsePositivesBlocked++
            Log.w(TAG, "🚫 Oferta rechazada: ${validation.reason}")
            return
        }

        // PASO 4: Deduplicación
        if (!isNewOffer(offer)) {
            _duplicatesFiltered++
            Log.d(TAG, "🔄 Oferta duplicada filtrada")
            return
        }

        // PASO 5: Emitir oferta válida
        _successfulDetections++
        Log.i(TAG, "✅ Oferta detectada (ML Kit offline) - Total: $_successfulDetections")
        handleValidOffer(offer)
        logTelemetry()
    }

    private fun validateOffer(offer: TripOffer): ValidationResult {
        if (offer.grossPrice !in MIN_PRICE_CLP..MAX_PRICE_CLP) {
            return ValidationResult(false, "Precio fuera de rango: ${offer.grossPrice} CLP")
        }

        val totalDist = offer.totalDistanceKm
        if (totalDist < MIN_DISTANCE_KM || totalDist > MAX_DISTANCE_KM) {
            return ValidationResult(false, "Distancia fuera de rango: $totalDist km")
        }

        if (offer.estimatedTimeMinutes > 0 && offer.estimatedTimeMinutes > MAX_TIME_MINUTES) {
            return ValidationResult(false, "Tiempo fuera de rango: ${offer.estimatedTimeMinutes} min")
        }

        val pricePerKm = offer.grossPrice.toDouble() / totalDist
        if (pricePerKm < 100 || pricePerKm > 10000) {
            return ValidationResult(false, "Precio/km irreal: $pricePerKm CLP/km")
        }

        if (offer.estimatedTimeMinutes > 0) {
            val avgSpeed = (totalDist / offer.estimatedTimeMinutes) * 60
            if (avgSpeed < 5 || avgSpeed > 120) {
                return ValidationResult(false, "Velocidad irreal: $avgSpeed km/h")
            }
        }

        return ValidationResult(true, "Válida")
    }

    private data class OfferFingerprint(
        val timestamp: Long,
        val priceCLP: Int,
        val distanceX10: Int,
        val timeMinutes: Int
    )

    private val recentOffers = mutableListOf<OfferFingerprint>()
    private val offersMutex = Mutex()

    private suspend fun isNewOffer(offer: TripOffer): Boolean {
        return offersMutex.withLock {
            val now = System.currentTimeMillis()

            val fingerprint = OfferFingerprint(
                timestamp = now,
                priceCLP = offer.grossPrice,
                distanceX10 = (offer.totalDistanceKm * 10).toInt(),
                timeMinutes = offer.estimatedTimeMinutes
            )

            recentOffers.removeAll { (now - it.timestamp) > DUPLICATE_THRESHOLD_MS }

            val isDuplicate = recentOffers.any { recent ->
                val priceDelta = Math.abs(recent.priceCLP - fingerprint.priceCLP)
                val distDelta = Math.abs(recent.distanceX10 - fingerprint.distanceX10)
                val timeMatch = recent.timeMinutes == 0 ||
                        fingerprint.timeMinutes == 0 ||
                        Math.abs(recent.timeMinutes - fingerprint.timeMinutes) <= TIME_TOLERANCE_MIN

                priceDelta <= PRICE_TOLERANCE_CLP &&
                        distDelta <= DISTANCE_TOLERANCE_KM_X10 &&
                        timeMatch
            }

            if (isDuplicate) return@withLock false

            recentOffers.add(fingerprint)
            if (recentOffers.size > 10) recentOffers.removeAt(0)

            return@withLock true
        }
    }

    private suspend fun handleValidOffer(offer: TripOffer) {
        try {
            val settings = cachedSettings
                ?: settingsDataStore.settings.first().also { cachedSettings = it }

            val result = calculateProfitability(offer, settings)

            val detectedOffer = DetectedOffer(
                offer = offer,
                netProfit = result.netProfit,
                pricePerKm = result.netPricePerKm,
                pricePerHour = result.netPricePerHour,
                isRecommended = result.isRecommended,
                confidence = offer.confidence.toDouble()
            )

            _offerFlow.emit(detectedOffer)
            notifyOverlay(detectedOffer)

            Log.i(
                TAG,
                "💰 Precio=${offer.grossPrice} Neto=${result.netProfit} " +
                        "Recomendada=${result.isRecommended} Confianza=${offer.confidence}"
            )
        } catch (e: Exception) {
            _lastError.value = "Error calculando rentabilidad: ${e.message}"
            Log.e(TAG, "❌ Error en handleValidOffer", e)
        }
    }

    fun stopDetection() {
        if (!_isActive.value) return

        _isActive.value = false
        cachedSettings = null
        detectionJob?.cancel()
        detectionJob = null

        scope.launch {
            offersMutex.withLock { recentOffers.clear() }
        }

        Log.i(
            TAG,
            "🛑 Detenido. Éxito=$_successfulDetections Fallidos=$_failedDetections " +
                    "Duplicados=$_duplicatesFiltered FalsoPos=$_falsePositivesBlocked"
        )
    }

    private fun notifyOverlay(detected: DetectedOffer) {
        try {
            val intent = Intent(context, OverlayService::class.java).apply {
                action = OverlayService.ACTION_SHOW_OFFER
                putExtra(OverlayService.EXTRA_OFFER_PICKUP_KM, detected.offer.pickupDistanceKm)
                putExtra(OverlayService.EXTRA_OFFER_TRIP_KM, detected.offer.tripDistanceKm)
                putExtra(OverlayService.EXTRA_OFFER_TIME, detected.offer.estimatedTimeMinutes)
                putExtra(OverlayService.EXTRA_OFFER_PRICE, detected.offer.grossPrice)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error notificando overlay", e)
        }
    }

    private fun logTelemetry() {
        if (_successfulDetections > 0 && _successfulDetections % 10 == 0) {
            val total = _successfulDetections + _failedDetections
            val rate = if (total > 0) (_successfulDetections * 100f / total).toInt() else 0
            Log.i(TAG, "📊 Detecciones=$_successfulDetections Tasa=$rate% Duplicados=$_duplicatesFiltered")
        }
    }

    fun release() {
        stopDetection()
        screenCaptureHelper.release()
        ocrRecognizer.close()
        Log.i(TAG, "🧹 Recursos liberados")
    }

    fun getStats() = DetectionStats(
        _successfulDetections, _failedDetections, _duplicatesFiltered, _falsePositivesBlocked
    )

    data class DetectedOffer(
        val offer: TripOffer,
        val netProfit: Int,
        val pricePerKm: Double,
        val pricePerHour: Double,
        val isRecommended: Boolean,
        val confidence: Double = 0.0
    )

    data class ValidationResult(val isValid: Boolean, val reason: String)

    data class DetectionStats(
        val successfulDetections: Int,
        val failedDetections: Int,
        val duplicatesFiltered: Int,
        val falsePositivesBlocked: Int
    )
}