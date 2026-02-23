package com.lifeos.feature.driver.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.view.animation.AnimationUtils
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.lifeos.core.common.Logger
import com.lifeos.core.common.formatAsCLP
import com.lifeos.feature.driver.R
import com.lifeos.feature.driver.data.DriverSettingsDataStore
import com.lifeos.feature.driver.data.repository.TripRepository
import com.lifeos.feature.driver.databinding.OverlayDriverOfferBinding
import com.lifeos.feature.driver.domain.model.ProfitabilityResult
import com.lifeos.core.common.model.TripOffer
import com.lifeos.feature.driver.domain.usecase.CalculateProfitabilityUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Overlay Service — informativo sin botones
 *
 * Cambios respecto a la versión anterior:
 * - Sin btnAccept / btnReject — el conductor decide en la app Uber directamente
 * - Fondo rojo/verde dinámico aplicado sobre containerBackground
 * - tvPricePerHour y tvPricePerKm muestran métricas BRUTAS (no netas)
 *   → más útil en el momento de decisión, igual que en la imagen de referencia
 * - tvNetProfit muestra el líquido real (descontando SII + bencina)
 * - tvRecommendation: "RECHAZAR: $X.XXX" o "ACEPTAR: $X.XXX"
 * - Self-loop fix: offerParser.isOverlayCurrentlyVisible = true/false
 */
@AndroidEntryPoint
class OverlayService : Service() {

    @Inject lateinit var settingsDataStore: DriverSettingsDataStore
    @Inject lateinit var tripRepository: TripRepository
    @Inject lateinit var calculateProfitability: CalculateProfitabilityUseCase
    @Inject lateinit var ocrOfferDetector: OcrOfferDetector
    @Inject lateinit var offerParser: OfferParser
    @Inject lateinit var logger: Logger

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var windowManager: WindowManager? = null

    private var binding: OverlayDriverOfferBinding? = null
    private var overlayView: View? = null
    private var statusView: View? = null

    private var currentOffer: TripOffer? = null
    private var currentResult: ProfitabilityResult? = null

    private val hideHandler = Handler(Looper.getMainLooper())
    private val hideRunnable = Runnable { hideOverlay() }

    // Cuánto tiempo se muestra el overlay antes de desaparecer solo
    private val OVERLAY_DURATION_MS = 9000L

    // Colores rojo/verde del overlay (coinciden con la imagen de referencia)
    private val COLOR_REJECT = 0xCCE53935.toInt()  // rojo semitransparente
    private val COLOR_ACCEPT = 0xCC2E7D32.toInt()  // verde oscuro semitransparente

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "driver_overlay_channel"
        const val ACTION_START = "com.lifeos.driver.START"
        const val ACTION_STOP = "com.lifeos.driver.STOP"
        const val ACTION_SHOW_OFFER = "com.lifeos.driver.SHOW_OFFER"
        const val ACTION_HIDE_OVERLAY = "com.lifeos.driver.HIDE_OVERLAY"

        const val EXTRA_OFFER_PICKUP_KM = "pickup_km"
        const val EXTRA_OFFER_TRIP_KM = "trip_km"
        const val EXTRA_OFFER_TIME = "time"
        const val EXTRA_OFFER_PRICE = "price"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "data"
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                startForeground(NOTIFICATION_ID, createNotification())
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }
                if (resultCode != 0 && resultData != null) {
                    ocrOfferDetector.initializeWithProjection(resultCode, resultData)
                    ocrOfferDetector.startDetection()
                }
                showStatusIndicator()
            }
            ACTION_STOP -> {
                ocrOfferDetector.stopDetection()
                hideStatusIndicator()
                hideOverlay()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_SHOW_OFFER -> {
                val offer = TripOffer(
                    pickupDistanceKm = intent.getDoubleExtra(EXTRA_OFFER_PICKUP_KM, 0.0),
                    tripDistanceKm = intent.getDoubleExtra(EXTRA_OFFER_TRIP_KM, 0.0),
                    totalDistanceKm = intent.getDoubleExtra(EXTRA_OFFER_PICKUP_KM, 0.0) +
                            intent.getDoubleExtra(EXTRA_OFFER_TRIP_KM, 0.0),
                    estimatedTimeMinutes = intent.getIntExtra(EXTRA_OFFER_TIME, 0),
                    grossPrice = intent.getIntExtra(EXTRA_OFFER_PRICE, 0),
                    rawText = ""
                )
                showOfferOverlay(offer)
            }
            ACTION_HIDE_OVERLAY -> hideOverlay()
        }
        return START_STICKY
    }

    private fun showOfferOverlay(offer: TripOffer) {
        hideHandler.removeCallbacks(hideRunnable)
        scope.launch {
            try {
                val settings = settingsDataStore.settings.first()
                val result = calculateProfitability(offer, settings)
                currentOffer = offer
                currentResult = result

                if (overlayView != null && overlayView?.isAttachedToWindow == true && binding != null) {
                    updateOverlayContent(offer, result)
                } else {
                    createOverlayView(offer, result)
                    overlayView?.startAnimation(
                        AnimationUtils.loadAnimation(this@OverlayService, R.anim.anim_slide_up_enter)
                    )
                }

                // Self-loop fix: activar DESPUÉS de que el overlay está en pantalla
                offerParser.isOverlayCurrentlyVisible = true
                hideHandler.postDelayed(hideRunnable, OVERLAY_DURATION_MS)

            } catch (e: Exception) {
                logger.e("OverlayService", "Error showing overlay", e)
            }
        }
    }

    private fun createOverlayView(offer: TripOffer, result: ProfitabilityResult) {
        try {
            val themedContext = ContextThemeWrapper(
                this,
                com.google.android.material.R.style.Theme_MaterialComponents_DayNight
            )
            binding = OverlayDriverOfferBinding.inflate(LayoutInflater.from(themedContext))
            overlayView = binding?.root

            updateOverlayContent(offer, result)

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                // Esquina superior izquierda, igual que en la imagen de referencia
                gravity = Gravity.TOP or Gravity.START
                x = 16
                y = 80
            }
            windowManager?.addView(overlayView, params)

        } catch (e: Exception) {
            logger.e("OverlayService", "Error creating overlay", e)
        }
    }

    /**
     * Rellena el binding con los datos calculados.
     *
     * tvRecommendation → "RECHAZAR: $ 3.421" o "ACEPTAR: $ 5.200"
     * tvPricePerHour   → métricas BRUTAS (precio bruto / tiempo en horas)
     * tvPricePerKm     → métricas BRUTAS (precio bruto / km total)
     * tvTripDetails    → "20 min (10,6 km) total"
     * tvNetProfit      → "Neto: $ 2.100"
     * containerBackground → rojo si rechazar, verde si aceptar
     */
    private fun updateOverlayContent(offer: TripOffer, result: ProfitabilityResult) {
        try {
            binding?.apply {
                val isRecommended = result.isRecommended
                val bgColor = if (isRecommended) COLOR_ACCEPT else COLOR_REJECT

                // Fondo del contenedor — rojo o verde con bordes redondeados
                val bg = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 28f  // ~14dp en px
                    setColor(bgColor)
                }
                containerBackground.background = bg

                // Fila 1: badge + precio bruto
                val badge = if (isRecommended) "ACEPTAR" else "RECHAZAR"
                tvRecommendation.text = "$badge: ${offer.grossPrice.formatAsCLP()}"

                // Fila 2: métricas BRUTAS (igual que en la imagen de referencia)
                // bruto/h = (grossPrice / totalMinutes) * 60
                // bruto/km = grossPrice / totalDistanceKm
                val brutoPorHora = if (offer.estimatedTimeMinutes > 0)
                    ((offer.grossPrice.toDouble() / offer.estimatedTimeMinutes) * 60).toInt()
                else 0
                val brutoPorKm = if (offer.totalDistanceKm > 0)
                    (offer.grossPrice.toDouble() / offer.totalDistanceKm).toInt()
                else 0

                tvPricePerHour.text = "${brutoPorHora.formatAsCLP()} /h"
                tvPricePerKm.text = "${brutoPorKm.formatAsCLP()} /km"

                // Fila 3: tiempo y distancia total
                val distStr = String.format("%.1f", offer.totalDistanceKm).replace(".", ",")
                tvTripDetails.text = "${offer.estimatedTimeMinutes} min ($distStr km) total"

                // Fila 4: neto real (ya descontado SII + bencina)
                tvNetProfit.text = "Neto: ${result.netProfit.formatAsCLP()}"
            }
        } catch (e: Exception) {
            logger.e("OverlayService", "Error updating overlay", e)
        }
    }

    private fun hideOverlay() {
        hideHandler.removeCallbacks(hideRunnable)
        // Self-loop fix: desactivar ANTES de remover la vista
        offerParser.isOverlayCurrentlyVisible = false
        if (overlayView != null) {
            try { windowManager?.removeView(overlayView) }
            catch (e: Exception) { logger.e("OverlayService", "Error removing overlay", e) }
            overlayView = null
            binding = null
        }
        currentOffer = null
        currentResult = null
    }

    // ═══════════════════════════════════════════════════
    // STATUS INDICATOR (el ojo OCR en esquina)
    // ═══════════════════════════════════════════════════

    private fun showStatusIndicator() {
        if (statusView != null) return
        try {
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.END; x = 12; y = 140 }
            statusView = createStatusIndicatorView().also { windowManager?.addView(it, params) }
        } catch (e: Exception) {
            logger.e("OverlayService", "Error showing status", e)
        }
    }

    private fun createStatusIndicatorView(): View {
        val dp = resources.displayMetrics.density
        val sz = (40 * dp).toInt()
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xCC000000.toInt())
                setStroke((2 * dp).toInt(), 0xFF4CAF50.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(sz, sz)
            addView(TextView(this@OverlayService).apply {
                text = "👁"; textSize = 14f; gravity = Gravity.CENTER
            })
            // "OCR" está en SELF_OVERLAY_UNIQUE_TEXTS del OfferParser
            addView(TextView(this@OverlayService).apply {
                text = "OCR"; textSize = 7f
                setTextColor(0xFF4CAF50.toInt()); gravity = Gravity.CENTER
            })
            startAnimation(android.view.animation.AlphaAnimation(1f, 0.3f).apply {
                duration = 900
                repeatMode = android.view.animation.Animation.REVERSE
                repeatCount = android.view.animation.Animation.INFINITE
            })
        }
    }

    private fun hideStatusIndicator() {
        statusView?.let {
            try { it.clearAnimation(); windowManager?.removeView(it) }
            catch (e: Exception) { logger.e("OverlayService", "Error hiding status", e) }
            statusView = null
        }
    }

    // ═══════════════════════════════════════════════════
    // NOTIFICATION
    // ═══════════════════════════════════════════════════

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Driver Assistant", NotificationManager.IMPORTANCE_LOW)
                .apply { description = "Monitoreo de ofertas Uber" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    private fun createNotification(): Notification {
        val stopIntent = Intent(this, OverlayService::class.java).apply { action = ACTION_STOP }
        val pi = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Driver Assistant Activo")
            .setContentText("Esperando ofertas Uber...")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .addAction(android.R.drawable.ic_delete, "Detener", pi)
            .setOngoing(true).build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        offerParser.isOverlayCurrentlyVisible = false
        hideStatusIndicator()
        hideOverlay()
        ocrOfferDetector.stopDetection()
        scope.cancel()
    }
}