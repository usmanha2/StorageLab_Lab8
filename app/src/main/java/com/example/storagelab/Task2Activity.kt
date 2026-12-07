package com.example.storagelab

import android.os.Bundle
import android.os.Environment
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask2Binding
import java.io.File
import java.io.FileNotFoundException
import java.util.Scanner

class Task2Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask2Binding

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask2Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Step 2: Write to internal storage (note.txt)
        b.btnWrite.setOnClickListener {
            val text = b.etInput.text.toString()
            openFileOutput("note.txt", MODE_PRIVATE).use {
                it.write(text.toByteArray())
            }
            show("Written: $text")
        }

        // Step 3: Read from internal storage
        b.btnRead.setOnClickListener {
            try {
                val text = openFileInput("note.txt").bufferedReader().use { it.readText() }
                show("Read: $text")
            } catch (e: FileNotFoundException) {
                show("note.txt does not exist yet")
            }
        }

        // Step 5: Report file locations & metadata
        b.btnInfo.setOnClickListener {
            val f = File(filesDir, "note.txt")
            show("filesDir = ${filesDir.absolutePath}")
            show("cacheDir = ${cacheDir.absolutePath}")
            show("exists = ${f.exists()}")
            show("length = ${f.length()} bytes")
        }

        // Step 6a: Write to cacheDir
        b.btnCache.setOnClickListener {
            File(cacheDir, "temp.txt").writeText("temporary data")
            show("Written to cacheDir")
        }

        // Step 6b: Write to external app-specific storage
        b.btnExternal.setOnClickListener {
            if (Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED) {
                val dir = getExternalFilesDir(null)
                File(dir, "ext.txt").writeText("external app-specific data")
                show("Written to: ${dir?.absolutePath}")
            } else {
                show("External storage is not available")
            }
        }

        // Modify C: Read from res/raw/sample.txt
        b.btnRaw.setOnClickListener {
            Scanner(resources.openRawResource(R.raw.sample)).use { sc ->
                while (sc.hasNextLine()) show(sc.nextLine())
            }
        }

        // Make Phase: Mini Note Manager (Save Named, List, Delete)
        b.btnSaveNamed.setOnClickListener {
            val name = b.etFileName.text.toString().trim()
            val content = b.etInput.text.toString()
            if (name.isEmpty()) {
                show("Error: File name cannot be blank")
                return@setOnClickListener
            }
            openFileOutput(name, MODE_PRIVATE).use {
                it.write(content.toByteArray())
            }
            show("Saved file: $name")
        }

        b.btnList.setOnClickListener {
            val files = fileList()
            if (files.isEmpty()) show("No files found in filesDir")
            else show("Files in filesDir:\n" + files.joinToString("\n"))
        }

        b.btnDelete.setOnClickListener {
            val name = b.etFileName.text.toString().trim()
            if (name.isEmpty()) {
                show("Error: Enter a file name to delete")
                return@setOnClickListener
            }
            val success = deleteFile(name)
            show(if (success) "Deleted: $name" else "Failed to delete (not found): $name")
        }
    }
}
