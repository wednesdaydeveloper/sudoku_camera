package com.example.myapplication.ocr

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.example.myapplication.sudoku.BoundingBox
import com.example.myapplication.sudoku.OcrToken
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

class OcrProcessor(
    private val recognizer: TextRecognizer,
    private val inputImageFactory: (Bitmap, Int) -> InputImage = { b, r -> InputImage.fromBitmap(b, r) },
    private val bitmapScaler: (Bitmap, Int) -> Bitmap = { bitmap, maxSize ->
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxSize && h <= maxSize) bitmap
        else {
            val scale = maxSize.toFloat() / maxOf(w, h)
            bitmap.scale((w * scale).toInt(), (h * scale).toInt())
        }
    }
) {
    constructor() : this(TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS))

    companion object {
        private val DIGIT_REGEX = Regex("[1-9]")
    }

    fun close() = recognizer.close()

    suspend fun countDigits(image: InputImage): Int = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { text ->
                var count = 0
                for (block in text.textBlocks) {
                    for (line in block.lines) {
                        for (element in line.elements) {
                            if (element.text.trim().matches(DIGIT_REGEX)) count++
                        }
                    }
                }
                cont.resume(count)
            }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }

    suspend fun process(bitmap: Bitmap, rotationDegrees: Int = 0): List<OcrToken> {
        val scaled = bitmapScaler(bitmap, 1024)
        val scaleX = bitmap.width.toFloat() / scaled.width
        val scaleY = bitmap.height.toFloat() / scaled.height
        val image = inputImageFactory(scaled, rotationDegrees)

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
                                    tokens.add(OcrToken(t.toInt(), BoundingBox(
                                        (box.left * scaleX).toInt(),
                                        (box.top * scaleY).toInt(),
                                        (box.right * scaleX).toInt(),
                                        (box.bottom * scaleY).toInt()
                                    )))
                                }
                            }
                        }
                    }
                    cont.resume(tokens)
                }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }
    }

}
