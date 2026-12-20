package com.alexa.sentinel.data.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

sealed interface OcrResult {
    data class Success(val text: String) : OcrResult
    data class Error(val message: String) : OcrResult
}

/**
 * Local on-device Latin text extraction powered by bundled Google ML Kit Text Recognition.
 * Images are processed directly from the Photo Picker URI and are never stored by Sentinel.
 */
class OcrTextExtractor(private val context: Context) {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractText(imageUri: Uri): OcrResult {
        val image = runCatching {
            InputImage.fromFilePath(context, imageUri)
        }.getOrElse {
            return OcrResult.Error(
                "Could not read the selected image. Try choosing a clear PNG or JPEG screenshot."
            )
        }

        return suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    val cleaned = visionText.text.trim()
                    if (cleaned.isBlank()) {
                        continuation.resume(
                            OcrResult.Error("No readable text was detected in that image. Try a sharper screenshot.")
                        )
                    } else {
                        continuation.resume(OcrResult.Success(cleaned))
                    }
                }
                .addOnFailureListener {
                    continuation.resume(
                        OcrResult.Error("On-device text recognition failed for this image. Please try another screenshot.")
                    )
                }
        }
    }
}
