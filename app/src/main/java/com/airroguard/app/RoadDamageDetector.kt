package com.airroguard.app

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel

/**
 * TFLite integration boundary.
 *
 * Put a trained, compatible model at app/src/main/assets/roadguard.tflite.
 * This starter deliberately does not claim detections until a real, validated
 * model and its matching output decoder are supplied.
 */
sealed class DetectionResult {
    data class Ready(val message: String) : DetectionResult()
    data class Unavailable(val message: String) : DetectionResult()
}

class RoadDamageDetector(context: Context) : AutoCloseable {
    private var interpreter: Interpreter? = null

    init {
        try {
            val modelFile = context.assets.openFd("roadguard.tflite")
            FileInputStream(modelFile.fileDescriptor).use { input ->
                val modelBuffer = input.channel.map(
                    FileChannel.MapMode.READ_ONLY,
                    modelFile.startOffset,
                    modelFile.declaredLength
                )
                interpreter = Interpreter(modelBuffer)
            }
        } catch (_: Exception) {
            interpreter = null
        }
    }

    fun status(): DetectionResult =
        if (interpreter == null) {
            DetectionResult.Unavailable(
                "AI model not installed. Camera and GPS are ready; add the trained roadguard.tflite model to enable detections."
            )
        } else {
            DetectionResult.Ready(
                "Model loaded. Output decoding must match the trained model's documented tensor format before results are shown."
            )
        }

    /**
     * The model's input size, normalization and output tensor format are model-specific.
     * We intentionally do not invent a generic decoder or produce false positives.
     * Implement preprocessing + output decoding after selecting/training the model.
     */
    fun detect(bitmap: Bitmap): DetectionResult {
        return status()
    }

    override fun close() {
        interpreter?.close()
        interpreter = null
    }
}
