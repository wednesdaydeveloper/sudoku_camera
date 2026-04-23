package com.example.myapplication.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.core.graphics.scale
import com.example.myapplication.sudoku.OcrToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class OcrProcessor {
    companion object {
        private val DIGIT_REGEX = Regex("[1-9]")
    }

    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun close() = recognizer.close()

    suspend fun process(bitmap: Bitmap, rotationDegrees: Int = 0): List<OcrToken> {
        val scaled = scaleBitmap(bitmap, 1024)
        val scaleX = bitmap.width.toFloat() / scaled.width
        val scaleY = bitmap.height.toFloat() / scaled.height
        val image = InputImage.fromBitmap(scaled, rotationDegrees)

        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { text ->
                    val tokens = mutableListOf<OcrToken>()
                    for (block in text.textBlocks) {
                        for (line in block.lines) {
                            for (element in line.elements) {
                                val t = element.text.trim()
                                if (t.matches(DIGIT_REGEX)) {
                                    val box = element.boundingBox ?: continue
                                    val scaledBox = Rect(
                                        (box.left * scaleX).toInt(),
                                        (box.top * scaleY).toInt(),
                                        (box.right * scaleX).toInt(),
                                        (box.bottom * scaleY).toInt()
                                    )
                                    tokens.add(OcrToken(t.toInt(), scaledBox))
                                }
                            }
                        }
                    }
                    cont.resume(tokens)
                }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }
    }

    private fun scaleBitmap(bitmap: Bitmap, maxSize: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxSize && h <= maxSize) return bitmap
        val scale = maxSize.toFloat() / maxOf(w, h)
        return bitmap.scale((w * scale).toInt(), (h * scale).toInt())
    }
}
