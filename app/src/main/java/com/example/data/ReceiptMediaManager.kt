package com.example.data

import android.content.Context
import com.example.domain.ReceiptOcrParser
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

object ReceiptMediaManager {

    fun createCameraCaptureUri(context: Context): Pair<Uri, File> {
        val cacheDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val tempFile = File(cacheDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile,
        )
        return uri to tempFile
    }

    suspend fun persistImageFromUri(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
            }.getOrNull()
        }

    suspend fun persistImageFromFile(context: Context, sourceFile: File): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                if (!sourceFile.exists() || sourceFile.length() <= 0L) return@withContext null
                val receiptsDir = File(context.filesDir, "receipts").apply { mkdirs() }
                val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                sourceFile.copyTo(destFile, overwrite = true)
                sourceFile.delete()
                if (destFile.exists() && destFile.length() > 0L) destFile.absolutePath else null
            }.getOrNull()
        }

    fun deleteReceiptFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        }
    }

    suspend fun recognizeTextFromFile(context: Context, filePath: String): String {
        val image = InputImage.fromFilePath(context, Uri.fromFile(File(filePath)))
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { visionText ->
                    recognizer.close()
                    if (continuation.isActive) {
                        val lines = visionText.textBlocks.flatMap { it.lines }
                        val fragments = lines.mapNotNull { line ->
                            val box = line.boundingBox ?: return@mapNotNull null
                            ReceiptOcrParser.Fragment(
                                line.text, box.left, box.exactCenterY(), box.height(),
                            )
                        }
                        val text = if (fragments.isNotEmpty() && fragments.size == lines.size) {
                            ReceiptOcrParser.readRows(fragments)
                        } else visionText.text
                        continuation.resume(text)
                    }
                }
                .addOnFailureListener { error ->
                    recognizer.close()
                    if (continuation.isActive) {
                        continuation.resumeWithException(error)
                    }
                }
        }
    }
}
