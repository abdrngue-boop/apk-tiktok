package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class MlKitOcrEngine {

    private val recognizer: TextRecognizer =
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    suspend fun analyzeBitmap(
        bitmap: Bitmap,
        trackedHandles: List<String>,
        preferredTargetHandle: String? = null,
        overlayExcludeRect: Rect? = null
    ): OcrAnalysisResult {
        val inputImage = InputImage.fromBitmap(bitmap, 0)
        val visionText = recognizeText(inputImage)
        val lines = extractLines(visionText)
        return TikTokFollowParser.analyze(
            lines = lines,
            imageHeight = bitmap.height,
            trackedHandles = trackedHandles,
            preferredTargetHandle = preferredTargetHandle,
            overlayExcludeRect = overlayExcludeRect
        )
    }

    suspend fun analyzeUri(
        context: Context,
        uri: Uri,
        trackedHandles: List<String>,
        preferredTargetHandle: String? = null
    ): OcrAnalysisResult = withContext(Dispatchers.IO) {
        val bitmap = decodeBitmap(context, uri)
        try {
            analyzeBitmap(
                bitmap = bitmap,
                trackedHandles = trackedHandles,
                preferredTargetHandle = preferredTargetHandle,
                overlayExcludeRect = null
            )
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private suspend fun recognizeText(image: InputImage): Text =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                }
                .addOnFailureListener { error ->
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
        }

    private fun extractLines(visionText: Text): List<OcrTextLine> {
        val result = mutableListOf<OcrTextLine>()
        for (block in visionText.textBlocks) {
            for (line in block.lines) {
                result.add(OcrTextLine(text = line.text, bounds = line.boundingBox))
            }
        }
        return result
    }

    @Suppress("DEPRECATION")
    private fun decodeBitmap(context: Context, uri: Uri): Bitmap {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    }

    fun close() {
        recognizer.close()
    }
}
