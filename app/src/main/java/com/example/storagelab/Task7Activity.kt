package com.example.storagelab

import android.database.sqlite.SQLiteConstraintException
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask7Binding
import kotlinx.coroutines.launch

class Task7Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask7Binding
    private lateinit var dao: RelationalDao

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask7Binding.inflate(layoutInflater)
        setContentView(b.root)

        dao = RelationalRoomDatabase.getInstance(this).relationalDao()

        // Observe One-to-Many FolderWithTasks stream
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeFoldersWithTasks().collect { list ->
                    val text = buildString {
                        if (list.isEmpty()) {
                            append("No folders yet. Create a folder first!")
                        } else {
                            list.forEach { item ->
                                append("📁 Folder #${item.folder.folderId}: ${item.folder.folderName} (${item.tasks.size} tasks)\n")
                                item.tasks.forEach { t ->
                                    append("   └─ [Task #${t.taskId}] ${t.taskTitle} (Priority: ${t.priority})\n")
                                }
                                append("\n")
                            }
                        }
                    }
                    b.tvOutput.text = text
                    Log.d("LAB", "Observed ${list.size} folders with relations")
                }
            }
        }

        b.btnAddFolder.setOnClickListener {
            val name = b.etFolderName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(this, "Enter folder name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                val id = dao.insertFolder(FolderEntity(folderName = name))
                Toast.makeText(this@Task7Activity, "Created Folder #$id", Toast.LENGTH_SHORT).show()
                b.etFolderName.text.clear()
            }
        }

        b.btnAddTask.setOnClickListener {
            val folderId = b.etTargetFolderId.text.toString().toIntOrNull()
            val title = b.etTaskTitle.text.toString().trim()
            val priority = b.etPriority.text.toString().toIntOrNull() ?: 1

            if (folderId == null || title.isEmpty()) {
                Toast.makeText(this, "Provide valid Folder ID and Task Title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                try {
                    val taskId = dao.insertTask(
                        TaskItemEntity(
                            ownerFolderId = folderId,
                            taskTitle = title,
                            priority = priority
                        )
                    )
                    Toast.makeText(this@Task7Activity, "Added Task #$taskId to Folder #$folderId", Toast.LENGTH_SHORT).show()
                    b.etTaskTitle.text.clear()
                } catch (_: SQLiteConstraintException) {
                    Toast.makeText(this@Task7Activity, "Foreign Key Error: Folder #$folderId does not exist!", Toast.LENGTH_LONG).show()
                }
            }
        }

        b.btnDeleteFolder.setOnClickListener {
            val folderId = b.etTargetFolderId.text.toString().toIntOrNull()
            if (folderId == null) {
                Toast.makeText(this, "Enter Folder ID to delete", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            lifecycleScope.launch {
                val deleted = dao.deleteFolderById(folderId)
                Toast.makeText(this@Task7Activity, "Deleted $deleted folder(s) & cascaded child tasks", Toast.LENGTH_SHORT).show()
            }
        }
    }
}