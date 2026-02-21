package com.vyshnavi.yolov3detection

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.vyshnavi.yolov3detection.db.AppDatabase
import com.vyshnavi.yolov3detection.db.Person
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PeopleActivity : AppCompatActivity() {

    private lateinit var recycler: RecyclerView
    private lateinit var tvEmpty: android.widget.TextView
    private lateinit var db: AppDatabase
    private lateinit var adapter: PersonAdapter
    private var pendingPhotoUri: Uri? = null
    private var pendingName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_people)
        db = AppDatabase.getInstance(this)
        recycler = findViewById(R.id.recycler)
        tvEmpty = findViewById(R.id.tvEmpty)
        recycler.layoutManager = LinearLayoutManager(this)
        adapter = PersonAdapter(db) { person -> deletePerson(person) }
        recycler.adapter = adapter
        findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabAdd).setOnClickListener { showAddDialog() }
        loadList()
        FaceEmbeddingHelper.init(this)
    }

    private fun loadList() {
        lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) { db.personDao().getAll() }
            adapter.submitList(list)
            tvEmpty.visibility = if (list.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    private fun showAddDialog() {
        val input = EditText(this).apply {
            hint = "Person name"
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(this)
            .setTitle("Add person")
            .setMessage("Enter name, then take a clear face photo.")
            .setView(input)
            .setPositiveButton("Take photo") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isNotEmpty()) takePhoto(name)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun takePhoto(name: String) {
        val file = File(filesDir, "faces").apply { if (!exists()) mkdirs() }
        val photoFile = File(file, "${name.replace(" ", "_")}_${System.currentTimeMillis()}.jpg")
        pendingPhotoUri = Uri.fromFile(photoFile)
        pendingName = name
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).putExtra(MediaStore.EXTRA_OUTPUT, pendingPhotoUri)
        startActivityForResult(intent, REQ_CAPTURE)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQ_CAPTURE || resultCode != RESULT_OK) {
            pendingName = null
            pendingPhotoUri = null
            return
        }
        val name = pendingName ?: return
        val uri = pendingPhotoUri ?: return
        pendingName = null
        pendingPhotoUri = null
        processPhotoAndSave(name, uri)
    }

    private fun processPhotoAndSave(name: String, uri: Uri) {
        lifecycleScope.launch {
            val path = uri.path ?: return@launch
            val bitmap = BitmapFactory.decodeFile(path) ?: return@launch
            val options = FaceDetectorOptions.Builder().setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST).build()
            val detector = FaceDetection.getClient(options)
            val image = InputImage.fromFilePath(this@PeopleActivity, uri)
            val faces = try {
                withContext(Dispatchers.IO) { detector.process(image).result }
            } catch (e: Exception) {
                emptyList()
            }
            if (faces.isEmpty()) {
                runOnUiThread { Toast.makeText(this@PeopleActivity, "No face detected. Try a clearer photo.", Toast.LENGTH_LONG).show() }
                return@launch
            }
            val face = faces.first()
            val box = face.boundingBox
            val crop = android.graphics.Bitmap.createBitmap(bitmap,
                box.left.coerceAtLeast(0), box.top.coerceAtLeast(0),
                box.width().coerceAtMost(bitmap.width - box.left), box.height().coerceAtMost(bitmap.height - box.top))
            var embedding: String? = null
            FaceEmbeddingHelper.computeEmbedding(crop)?.let { emb ->
                embedding = FaceEmbeddingHelper.embeddingToString(emb)
            }
            val person = Person(name = name, photoPath = path, embedding = embedding)
            withContext(Dispatchers.IO) { db.personDao().insert(person) }
            loadList()
            runOnUiThread { Toast.makeText(this@PeopleActivity, "Added: $name", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun deletePerson(person: Person) {
        AlertDialog.Builder(this)
            .setTitle("Delete ${person.name}?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { db.personDao().deleteById(person.id) }
                    loadList()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    companion object {
        private const val REQ_CAPTURE = 2001
    }
}
