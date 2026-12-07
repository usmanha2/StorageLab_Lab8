package com.example.storagelab

import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask5Binding

class Task5Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask5Binding
    private lateinit var dbHelper: NotesDbHelper

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask5Binding.inflate(layoutInflater)
        setContentView(b.root)

        dbHelper = NotesDbHelper(this)

        b.btnInsert.setOnClickListener {
            val title = b.etTitle.text.toString().trim()
            val body = b.etBody.text.toString().trim()
            if (title.isEmpty()) {
                show("Error: Title cannot be empty")
                return@setOnClickListener
            }
            val rowId = dbHelper.insertNote(title, body)
            show("Inserted row ID = $rowId ($title)")
        }

        b.btnReadAll.setOnClickListener {
            val notes = dbHelper.getNotes()
            show("--- All Notes (${notes.size}) ---")
            notes.forEach { show("[#${it.id}] ${it.title}: ${it.body}") }
        }

        b.btnSearch.setOnClickListener {
            val keyword = b.etTitle.text.toString().trim()
            val results = dbHelper.getNotes(keyword)
            show("--- Search '$keyword' (${results.size} matches) ---")
            results.forEach { show("[#${it.id}] ${it.title}: ${it.body}") }
        }

        b.btnUpdate.setOnClickListener {
            val id = b.etNoteId.text.toString().toLongOrNull()
            val newTitle = b.etTitle.text.toString().trim()
            if (id == null || newTitle.isEmpty()) {
                show("Error: Provide valid ID and new Title")
                return@setOnClickListener
            }
            val affected = dbHelper.updateNoteTitle(id, newTitle)
            show("Updated $affected row(s) for ID #$id")
        }

        b.btnDelete.setOnClickListener {
            val id = b.etNoteId.text.toString().toLongOrNull()
            if (id == null) {
                show("Error: Provide valid ID to delete")
                return@setOnClickListener
            }
            val deleted = dbHelper.deleteNote(id)
            show("Deleted $deleted row(s) for ID #$id")
        }

        b.btnBatchTx.setOnClickListener {
            val batch = listOf(
                "Tx Note 1" to "Atomic insert 1",
                "Tx Note 2" to "Atomic insert 2",
                "Tx Note 3" to "Atomic insert 3"
            )
            val ok = dbHelper.insertBatchWithTransaction(batch)
            show("Batch Transaction committed = $ok")
        }
    }

    override fun onDestroy() {
        dbHelper.close()
        super.onDestroy()
    }
}