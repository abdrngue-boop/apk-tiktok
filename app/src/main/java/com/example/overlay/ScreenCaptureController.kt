package com.example.overlay

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.HandlerThread
import android.util.DisplayMetrics
import android.util.Log
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class ScreenCaptureController(
    private val context: Context,
    private val onProjectionStopped: () -> Unit
) {
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var handlerThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private var captureWidth: Int = 720
    private var captureHeight: Int = 1280
    private var scaleX: Float = 1f
    private var scaleY: Float = 1f

    val isReady: Boolean
        get() = mediaProjection != null && imageReader != null

    fun start(resultCode: Int, data: Intent): Boolean {
        stop()
        return try {
            val projectionManager =
                context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = projectionManager.getMediaProjection(resultCode, data) ?: return false

            val thread = HandlerThread("FollowPerkCapture").apply { start() }
            val handler = Handler(thread.looper)
            handlerThread = thread
            captureHandler = handler

            val metrics = getDisplayMetrics()
            // Cap capture width at 1080px for fast, crisp on-device ML Kit OCR
            val maxDim = 1080
            val scale = if (metrics.widthPixels > maxDim) maxDim.toFloat() / metrics.widthPixels else 1f
            captureWidth = (metrics.widthPixels * scale).toInt().coerceAtLeast(360)
            captureHeight = (metrics.heightPixels * scale).toInt().coerceAtLeast(640)
            scaleX = captureWidth.toFloat() / metrics.widthPixels.coerceAtLeast(1)
            scaleY = captureHeight.toFloat() / metrics.heightPixels.coerceAtLeast(1)

            // Mandatory on Android 14+ (API 34+): register callback BEFORE createVirtualDisplay
            projection.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    Log.i(TAG, "MediaProjection stopped by system or user")
                    stop()
                    onProjectionStopped()
                }
            }, handler)

            val reader = ImageReader.newInstance(
                captureWidth,
                captureHeight,
                PixelFormat.RGBA_8888,
                2
            )

            val display = projection.createVirtualDisplay(
                "FollowPerkOcrDisplay",
                captureWidth,
                captureHeight,
                metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                handler
            )

            mediaProjection = projection
            imageReader = reader
            virtualDisplay = display
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize MediaProjection", e)
            stop()
            false
        }
    }

    fun mapScreenRectToCapture(left: Int, top: Int, right: Int, bottom: Int): android.graphics.Rect {
        return android.graphics.Rect(
            (left * scaleX).toInt(),
            (top * scaleY).toInt(),
            (right * scaleX).toInt(),
            (bottom * scaleY).toInt()
        )
    }

    suspend fun captureFrame(): Bitmap? = withContext(Dispatchers.Default) {
        val reader = imageReader ?: return@withContext null
        repeat(4) { attempt ->
            val image = try {
                reader.acquireLatestImage()
            } catch (e: Exception) {
                Log.w(TAG, "ImageReader acquire failed: ${e.message}")
                null
            }
            if (image != null) {
                try {
                    val plane = image.planes[0]
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * image.width
                    val paddedWidth = image.width + rowPadding / pixelStride
                    val fullBitmap = Bitmap.createBitmap(
                        paddedWidth,
                        image.height,
                        Bitmap.Config.ARGB_8888
                    )
                    fullBitmap.copyPixelsFromBuffer(buffer)
                    val cropped = if (paddedWidth != image.width) {
                        val trimmed = Bitmap.createBitmap(fullBitmap, 0, 0, image.width, image.height)
                        fullBitmap.recycle()
                        trimmed
                    } else {
                        fullBitmap
                    }
                    return@withContext cropped
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to convert captured frame to Bitmap", e)
                } finally {
                    image.close()
                }
            }
            if (attempt < 3) delay(120L)
        }
        null
    }

    fun stop() {
        try {
            virtualDisplay?.release()
        } catch (_: Exception) {
        }
        virtualDisplay = null

        try {
            imageReader?.close()
        } catch (_: Exception) {
        }
        imageReader = null

        try {
            mediaProjection?.stop()
        } catch (_: Exception) {
        }
        mediaProjection = null

        try {
            handlerThread?.quitSafely()
        } catch (_: Exception) {
        }
        handlerThread = null
        captureHandler = null
    }

    @Suppress("DEPRECATION")
    private fun getDisplayMetrics(): DisplayMetrics {
        val metrics = DisplayMetrics()
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        wm.defaultDisplay.getRealMetrics(metrics)
        return metrics
    }

    companion object {
        private const val TAG = "ScreenCaptureCtrl"
    }
}
