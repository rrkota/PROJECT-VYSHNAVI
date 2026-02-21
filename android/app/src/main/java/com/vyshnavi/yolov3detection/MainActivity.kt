package com.vyshnavi.yolov3detection

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.vyshnavi.yolov3detection.databinding.ActivityMainBinding
import com.vyshnavi.yolov3detection.db.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.task.vision.detector.ObjectDetector
import java.io.File
import java.nio.ByteBuffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Real-Time Object Detection - YOLOv3 / TFLite (Android)
 * Per Slide 24: TFLite, 15 FPS on 480p. Add detect.tflite to assets.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private var objectDetector: ObjectDetector? = null
    private var lastAnalysisTime = 0L
    private val minIntervalMs = 100L // ~10 FPS for detection

    /** Hold each detection on screen for this long after last time it was seen (ms). */
    private val displayHoldMs = 2500L
    private val persistentDetections = mutableListOf<Pair<DetectionResult, Long>>()
    private val lock = Any()

    /** TTS: speak object name; cooldown per label so we don't repeat every frame. */
    private var tts: TextToSpeech? = null
    private val lastSpokenTime = mutableMapOf<String, Long>()
    private val ttsCooldownMs = 3000L

    /** Log file for detections (saved on phone in app storage). */
    private var detectionLogFile: File? = null

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var lastFaceCheckTime = 0L
    private val faceCheckIntervalMs = 500L
    private var personsWithEmbeddings: List<com.vyshnavi.yolov3detection.db.Person> = emptyList()
    private val faceDetector by lazy {
        FaceDetection.getClient(FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        detectionLogFile = File(filesDir, "detection_log.txt")
        initTts()
        if (!hasCameraPermission()) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), REQUEST_CAMERA)
            return
        }
        initDetectorAndStartCamera()
        binding.btnPeople.setOnClickListener { startActivity(Intent(this, PeopleActivity::class.java)) }
        FaceEmbeddingHelper.init(this)
    }

    override fun onResume() {
        super.onResume()
        scope.launch {
            personsWithEmbeddings = withContext(Dispatchers.IO) {
                AppDatabase.getInstance(this@MainActivity).personDao().getAllWithEmbeddings()
            }
        }
    }

    private fun initTts() {
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }

    /** True if two boxes overlap (normalized coords). */
    private fun boxesOverlap(a: DetectionResult, b: DetectionResult): Boolean {
        return a.left < b.right && a.right > b.left && a.top < b.bottom && a.bottom > b.top
    }

    /** Merge new detections with persistent list; hold each for displayHoldMs after last seen. */
    private fun mergeAndPruneDetections(newList: List<DetectionResult>, now: Long): List<DetectionResult> {
        synchronized(lock) {
            for (d in newList) {
                val idx = persistentDetections.indexOfFirst { (existing, _) ->
                    existing.label == d.label && boxesOverlap(existing, d)
                }
                if (idx >= 0) {
                    persistentDetections[idx] = d to now
                } else {
                    persistentDetections.add(d to now)
                }
            }
            persistentDetections.removeAll { (_, time) -> now - time > displayHoldMs }
            return persistentDetections.map { it.first }
        }
    }

    private fun speakLabelAndLog(label: String) {
        val now = System.currentTimeMillis()
        if (lastSpokenTime.getOrDefault(label, 0L) + ttsCooldownMs > now) return
        lastSpokenTime[label] = now
        tts?.speak(label, TextToSpeech.QUEUE_FLUSH, null, null)
        detectionLogFile?.appendText("${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(now))}  $label\n")
    }

    private fun hasCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CAMERA && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            initDetectorAndStartCamera()
        } else {
            Toast.makeText(this, "Camera permission required.", Toast.LENGTH_LONG).show()
        }
    }

    /** Load TFLite model from assets into a direct ByteBuffer (no cache). */
    private fun loadModelFromAssets(assetName: String): ByteBuffer? {
        return try {
            val bytes = assets.open(assetName).use { it.readBytes() }
            val buffer = ByteBuffer.allocateDirect(bytes.size)
            buffer.put(bytes)
            buffer.rewind()
            buffer
        } catch (e: Exception) {
            Log.e(TAG, "loadModelFromAssets failed", e)
            null
        }
    }

    private fun initDetectorAndStartCamera() {
        binding.tvStatus.text = "Loading model..."
        val modelBuffer = loadModelFromAssets("detect.tflite")
        if (modelBuffer == null) {
            binding.tvStatus.text = "Add detect.tflite to app assets. Run download_tflite_model.ps1"
            startCameraPreviewOnly()
            return
        }
        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setMaxResults(15)
            .setScoreThreshold(CONFIDENCE_THRESHOLD)
            .build()
        try {
            objectDetector = ObjectDetector.createFromBufferAndOptions(modelBuffer, options)
            binding.tvStatus.text = "Detection on – red labels, audio, log saved in app"
            startCameraWithDetection()
        } catch (e: Exception) {
            Log.e(TAG, "Model load failed", e)
            val msg = e.cause?.message ?: e.message ?: "Unknown error"
            binding.tvStatus.text = "Model failed: $msg. Use detect.tflite with metadata (run download_tflite_model.ps1)."
            startCameraPreviewOnly()
        }
    }

    private fun startCameraPreviewOnly() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview)
            } catch (e: Exception) {
                binding.tvStatus.text = "Camera error: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun startCameraWithDetection() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.previewView.surfaceProvider)
            }
            val imageAnalysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also {
                    it.setAnalyzer(cameraExecutor) { imageProxy -> runDetection(imageProxy) }
                }
            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                binding.tvStatus.text = "Camera error: ${e.message}"
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun runDetection(imageProxy: ImageProxy) {
        if (objectDetector == null) {
            imageProxy.close()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastAnalysisTime < minIntervalMs) {
            imageProxy.close()
            return
        }
        lastAnalysisTime = now
        val bitmap = imageProxyToBitmap(imageProxy.image!!)
        imageProxy.close()
        if (bitmap == null) return
        try {
            val tensorImage = TensorImage.fromBitmap(bitmap)
            val results = objectDetector!!.detect(tensorImage)
            val viewW = binding.overlayView.width.toFloat()
            val viewH = binding.overlayView.height.toFloat()
            val imgW = bitmap.width.toFloat()
            val imgH = bitmap.height.toFloat()
            val scaleX = viewW / imgW
            val scaleY = viewH / imgH
            val scale = scaleX.coerceAtMost(scaleY)
            val offsetX = (viewW - imgW * scale) / 2f
            val offsetY = (viewH - imgH * scale) / 2f
            binding.overlayView.viewScaleX = scale
            binding.overlayView.viewScaleY = scale
            binding.overlayView.offsetX = offsetX
            binding.overlayView.offsetY = offsetY
            val now = System.currentTimeMillis()
            val list = results.map { detection ->
                val box = detection.boundingBox
                val label = detection.categories.firstOrNull()?.label ?: "?"
                val score = detection.categories.firstOrNull()?.score ?: 0f
                DetectionResult(label, score, box.left, box.top, box.right, box.bottom)
            }
            val displayList = mergeAndPruneDetections(list, now)
            list.map { it.label }.distinct().forEach { speakLabelAndLog(it) }
            runOnUiThread {
                binding.overlayView.detections = displayList
            }
            if (personsWithEmbeddings.isNotEmpty() && now - lastFaceCheckTime >= faceCheckIntervalMs) {
                lastFaceCheckTime = now
                runFaceRecognition(bitmap.copy(bitmap.config ?: android.graphics.Bitmap.Config.ARGB_8888, false), imgW, imgH)
            }
        } catch (_: Exception) { }
    }

    private fun runFaceRecognition(bitmap: android.graphics.Bitmap, imgW: Float, imgH: Float) {
        val image = InputImage.fromBitmap(bitmap, 0)
        faceDetector.process(image).addOnSuccessListener { faces ->
            if (faces.isEmpty()) {
                runOnUiThread { binding.overlayView.faceResults = emptyList() }
                return@addOnSuccessListener
            }
            scope.launch {
                val results = mutableListOf<FaceResult>()
                val persons = personsWithEmbeddings
                for (face in faces) {
                    val box = face.boundingBox
                    val crop = android.graphics.Bitmap.createBitmap(bitmap,
                        box.left.coerceIn(0, bitmap.width - 1), box.top.coerceIn(0, bitmap.height - 1),
                        box.width().coerceIn(1, bitmap.width - box.left),
                        box.height().coerceIn(1, bitmap.height - box.top))
                    val emb = FaceEmbeddingHelper.computeEmbedding(crop)
                    if (emb != null && persons.isNotEmpty()) {
                        var bestName: String? = null
                        var bestSim = 0f
                        for (p in persons) {
                            val saved = FaceEmbeddingHelper.stringToEmbedding(p.embedding ?: continue) ?: continue
                            val sim = FaceEmbeddingHelper.cosineSimilarity(emb, saved)
                            if (sim > bestSim && sim >= 0.5f) {
                                bestSim = sim
                                bestName = p.name
                            }
                        }
                        if (bestName != null) {
                            results.add(FaceResult(bestName, box.left / imgW, box.top / imgH, box.right / imgW, box.bottom / imgH))
                            speakLabelAndLog(bestName)
                        }
                    }
                }
                runOnUiThread { binding.overlayView.faceResults = results }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
        cameraExecutor.shutdown()
    }

    companion object {
        private const val TAG = "YOLOv3Detection"
        private const val REQUEST_CAMERA = 1001
        /** Only show/speak detections above this (reduces wrong labels like printer→toilet). */
        private const val CONFIDENCE_THRESHOLD = 0.65f
    }
}
