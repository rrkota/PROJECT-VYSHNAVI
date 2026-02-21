package com.vyshnavi.yolov3detection

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * Optional: computes face embedding from a face crop using a TFLite model.
 * Place face_embedding.tflite in assets (input: 112x112 or 160x160 RGB, output: 128/192 floats).
 * If no model is present, [computeEmbedding] returns null.
 */
object FaceEmbeddingHelper {
    private const val TAG = "FaceEmbedding"
    private const val MODEL_ASSET = "face_embedding.tflite"
    private const val INPUT_SIZE = 112

    private var interpreter: Interpreter? = null

    fun init(context: Context): Boolean {
        if (interpreter != null) return true
        return try {
            val buffer = context.assets.open(MODEL_ASSET).use { input ->
                val bytes = input.readBytes()
                ByteBuffer.allocateDirect(bytes.size).apply {
                    order(ByteOrder.nativeOrder())
                    put(bytes)
                    rewind()
                }
            }
            interpreter = Interpreter(buffer)
            Log.d(TAG, "Face embedding model loaded")
            true
        } catch (e: Exception) {
            Log.d(TAG, "No face_embedding.tflite in assets; person recognition by embedding disabled")
            false
        }
    }

    /** Input: face crop (any size). Resized to INPUT_SIZE x INPUT_SIZE. Returns embedding or null. */
    fun computeEmbedding(faceCrop: Bitmap): FloatArray? {
        val interp = interpreter ?: return null
        val resized = Bitmap.createScaledBitmap(faceCrop, INPUT_SIZE, INPUT_SIZE, true)
        val inputBuffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * 4).apply {
            order(ByteOrder.nativeOrder())
        }
        for (y in 0 until INPUT_SIZE) {
            for (x in 0 until INPUT_SIZE) {
                val p = resized.getPixel(x, y)
                inputBuffer.putFloat(((p shr 16) and 0xFF) / 255f)
                inputBuffer.putFloat(((p shr 8) and 0xFF) / 255f)
                inputBuffer.putFloat((p and 0xFF) / 255f)
            }
        }
        inputBuffer.rewind()
        val output = Array(1) { FloatArray(128) }
        try {
            interp.run(inputBuffer, output)
            return output[0]
        } catch (e: Exception) {
            Log.e(TAG, "Embedding run failed", e)
            return null
        }
    }

    fun embeddingToString(embedding: FloatArray): String = embedding.joinToString(",")
    fun stringToEmbedding(s: String): FloatArray? = try {
        s.split(",").map { it.trim().toFloat() }.toFloatArray()
    } catch (_: Exception) { null }

    /** Cosine similarity (0 to 1). Higher = more similar. */
    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size) return 0f
        var dot = 0f
        var na = 0f
        var nb = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = kotlin.math.sqrt(na) * kotlin.math.sqrt(nb)
        return if (denom > 0f) (dot / denom).coerceIn(-1f, 1f) else 0f
    }
}
