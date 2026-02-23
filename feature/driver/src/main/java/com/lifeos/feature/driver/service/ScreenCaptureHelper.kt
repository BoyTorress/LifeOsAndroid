package com.lifeos.feature.driver.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.WindowManager
import com.lifeos.core.common.Logger
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Screen Capture helper for taking screenshots of Uber offers
 * Optimized to capture only the relevant screen area to avoid false positives
 */
@Singleton
class ScreenCaptureHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: Logger
) {
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())

    private var screenWidth = 0
    private var screenHeight = 0

    // Callback required for Android 14+ (API 34)
    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            // Release resources when the MediaProjection is stopped
            virtualDisplay?.release()
            imageReader?.close()
            virtualDisplay = null
            imageReader = null
            mediaProjection = null
        }
    }

    /**
     * Initialize with MediaProjection from user permission
     */
    fun initialize(projection: MediaProjection) {
        this.mediaProjection = projection
        // IMPORTANT: Register callback BEFORE creating VirtualDisplay (Android 14+ requirement)
        projection.registerCallback(projectionCallback, handler)
        setupVirtualDisplay()
    }

    private fun setupVirtualDisplay() {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics) // Usar RealMetrics para tamaño real
        
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        val density = metrics.densityDpi

        imageReader = ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2)

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "LifeOS_OCR",
            screenWidth, screenHeight, density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null, handler
        )
    }

    /**
     * Capture current screen as Bitmap (full screen - legacy method)
     */
    fun captureScreen(): Bitmap? {
        val image = imageReader?.acquireLatestImage() ?: return null

        return try {
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * image.width

            val bitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)

            // Crop to actual screen size
            Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
        } finally {
            image.close()
        }
    }

    /**
     * Captura solo la región relevante (mitad inferior) para evitar leer el saldo superior
     * y mejorar el rendimiento del OCR.
     * 
     * Las ofertas de Uber siempre aparecen en el tercio inferior de la pantalla.
     * El saldo ($20.374) está arriba. Al recortar, eliminamos el falso positivo del saldo.
     */
    fun captureRelevantScreenArea(): Bitmap? {
        val image = imageReader?.acquireLatestImage() ?: return null

        return try {
            val planes = image.planes
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * image.width

            // Crear bitmap temporal completo
            val fullBitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            fullBitmap.copyPixelsFromBuffer(buffer)

            val cropHeight = (image.height * 0.85).toInt().coerceAtLeast(1)
            val startY = image.height - cropHeight

            val croppedBitmap = Bitmap.createBitmap(
                fullBitmap,
                0,
                startY,
                image.width,
                cropHeight
            )
            
            fullBitmap.recycle() // Liberar el original inmediatamente
            
            croppedBitmap
        } catch (e: Exception) {
            logger.e("ScreenCaptureHelper", "Error procesando frame de pantalla para OCR", e)
            null
        } finally {
            image.close()
        }
    }

    /**
     * Stop screen capture and release resources
     */
    fun release() {
        virtualDisplay?.release()
        imageReader?.close()
        mediaProjection?.stop()
        virtualDisplay = null
        imageReader = null
        mediaProjection = null
    }

    /**
     * Check if screen capture is active
     */
    fun isActive(): Boolean = mediaProjection != null && virtualDisplay != null
}
