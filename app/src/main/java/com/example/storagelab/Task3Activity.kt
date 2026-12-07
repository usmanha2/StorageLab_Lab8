package com.example.storagelab

import android.content.ContentValues
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask3Binding

class Task3Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask3Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // 1. Photo Picker (Single)
    private val pickSingleMedia = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            b.ivPreview.setImageURI(uri)
            show("Single Photo URI: $uri")
        } else {
            show("No photo selected")
        }
    }

    // 2. Photo Picker (Multiple - Make Phase, max 3)
    private val pickMultipleMedia = registerForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(3)
    ) { uris ->
        if (uris.isNotEmpty()) {
            b.ivPreview.setImageURI(uris.first())
            show("Selected ${uris.size} photos:")
            uris.forEach { show(" - $it") }
        } else {
            show("No photos selected")
        }
    }

    // 3. SAF Create Document
    private val createSafDoc = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            contentResolver.openOutputStream(uri)?.use { out ->
                val content = "Exported from StorageLab via SAF at ${System.currentTimeMillis()}"
                out.write(content.toByteArray())
            }
            show("SAF Created & Written to: $uri")
        } else {
            show("SAF Create cancelled")
        }
    }

    // 4. SAF Open Document + Persistable URI Permission (Modify Phase)
    private val openSafDoc = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                show("Persistable permission not supported by provider")
            }

            // Query display name & size
            contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) else "Unknown"
                    val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else -1L
                    show("SAF Opened: $name ($size bytes)")
                }
            }

            // Read file content
            val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            show("Content:\n$text")
        } else {
            show("SAF Open cancelled")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask3Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 1: Save generated Bitmap to MediaStore (Pictures/StorageLab)
        b.btnSaveMedia.setOnClickListener {
            val bmp = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            canvas.drawColor(Color.parseColor("#1976D2"))
            val paint = Paint().apply {
                color = Color.WHITE
                textSize = 36f
                isAntiAlias = true
            }
            canvas.drawText("StorageLab", 55f, 160f, paint)
            b.ivPreview.setImageBitmap(bmp)

            val filename = "lab_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/StorageLab")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    contentResolver.update(uri, values, null, null)
                }
                show("Saved to Gallery: $filename\nURI: $uri")
            } else {
                show("Failed to insert into MediaStore")
            }
        }

        // Step 2: Query own images from MediaStore
        b.btnQueryMedia.setOnClickListener {
            val projection = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE
            )
            contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                show("MediaStore Images Found: ${cursor.count}")
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
                while (cursor.moveToNext()) {
                    val name = cursor.getString(nameCol)
                    val size = cursor.getLong(sizeCol)
                    show(" • $name ($size bytes)")
                }
            }
        }

        // Step 3: Photo Picker (Single & Multiple)
        b.btnPickSingle.setOnClickListener {
            pickSingleMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        b.btnPickMulti.setOnClickListener {
            pickMultipleMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }

        // Step 4: Storage Access Framework (Create & Open)
        b.btnSafCreate.setOnClickListener {
            createSafDoc.launch("storagelab_export.txt")
        }

        b.btnSafOpen.setOnClickListener {
            openSafDoc.launch(arrayOf("text/plain"))
        }
    }
}