package com.example.storagelab

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask6Binding
import kotlinx.coroutines.launch

class Task6Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask6Binding
    private lateinit var dao: RoomNoteDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask6Binding.inflate(layoutInflater)
        setContentView(b.root)

        dao = AppRoomDatabase.getInstance(this).noteDao()

        // Observe Room Database reactively via Kotlin Flow
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAll().collect { notes ->
                    val display = buildString {
                        append("Total Notes: ${notes.size}\n\n")
                        notes.forEach { n ->
                            val pinTag = if (n.isPinned) "[PINNED] " else ""
                            append("#${n.id} $pinTag${n.title} (${n.category})\n")
                        }
                    }
                    b.tvOutput.text = display
                    Log.d("LAB", "Room Flow emitted ${notes.size} notes")
                }
            }
        }

        b.btnInsert.setOnClickListener {
            val title = b.etTitle.text.toString().trim()
            val cat = b.etCategory.text.toString().trim().ifEmpty { "General" }
            val pinned = b.cbPinned.isChecked

            if (title.isEmpty()) {
                Toast.makeText(this, "Enter a title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val id = dao.insert(RoomNote(title = title, category = cat, isPinned = pinned))
                Toast.makeText(this@Task6Activity, "Inserted ID #$id", Toast.LENGTH_SHORT).show()
            }
        }

        b.btnUpdate.setOnClickListener {
            val id = b.etNoteId.text.toString().toIntOrNull()
            val title = b.etTitle.text.toString().trim()
            val cat = b.etCategory.text.toString().trim().ifEmpty { "General" }
            val pinned = b.cbPinned.isChecked

            if (id == null || title.isEmpty()) {
                Toast.makeText(this, "Enter valid ID and Title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val count = dao.update(RoomNote(id = id, title = title, category = cat, isPinned = pinned))
                Toast.makeText(this@Task6Activity, "Updated $count row(s)", Toast.LENGTH_SHORT).show()
            }
        }

        b.btnDelete.setOnClickListener {
            val id = b.etNoteId.text.toString().toIntOrNull()
            if (id == null) {
                Toast.makeText(this, "Enter valid ID", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val count = dao.delete(RoomNote(id = id, title = "", category = ""))
                Toast.makeText(this@Task6Activity, "Deleted $count row(s)", Toast.LENGTH_SHORT).show()
            }
        }

        b.btnFilterCat.setOnClickListener {
            val cat = b.etCategory.text.toString().trim()
            lifecycleScope.launch {
                val filtered = dao.getByCategory(cat)
                b.tvOutput.text = "Filtered '$cat' (${filtered.size}):\n" +
                        filtered.joinToString("\n") { "#${it.id} ${it.title}" }
            }
        }

        b.btnClearAll.setOnClickListener {
            lifecycleScope.launch {
                dao.deleteAll()
            }
        }
    }
}