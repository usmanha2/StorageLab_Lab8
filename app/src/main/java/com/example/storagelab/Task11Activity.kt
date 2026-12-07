package com.example.storagelab

import android.os.Bundle
import android.os.StatFs
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.storagelab.databinding.ActivityTask11Binding
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class Task11Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask11Binding
    private lateinit var dao: RoomNoteDao

    companion object {
        private val KEY_BACKUP_COUNT = intPreferencesKey("capstone_backup_count")
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // SAF Exporter: Serialize all Room notes -> JSON -> User-chosen SAF URI
    private val exportBackupLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) {
            show("SAF Backup cancelled.")
            return@registerForActivityResult
        }

        lifecycleScope.launch {
            val allNotes = dao.observeAll().first()
            val root = JSONObject().apply {
                put("app", "StorageLab Capstone")
                put("exported_at", System.currentTimeMillis())
                put("total_records", allNotes.size)
            }
            val arr = JSONArray()
            allNotes.forEach { n ->
                arr.put(JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("category", n.category)
                    put("is_pinned", n.isPinned)
                })
            }
            root.put("notes", arr)

            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            }

            // Increment backup counter in Preferences DataStore
            dataStore.edit { prefs ->
                val prev = prefs[KEY_BACKUP_COUNT] ?: 0
                prefs[KEY_BACKUP_COUNT] = prev + 1
            }
            show("\n[SAF Backup Exported] ${allNotes.size} Room notes saved to:\n$uri")
        }
    }

    private fun folderSizeBytes(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        if (dir.isFile) return dir.length()
        return dir.listFiles()?.sumOf { folderSizeBytes(it) } ?: 0L
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask11Binding.inflate(layoutInflater)
        setContentView(b.root)

        dao = AppRoomDatabase.getInstance(this).noteDao()

        // 1. Observe DataStore profile & backup count reactively
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data.collect { prefs ->
                    val user = prefs[Task4Activity.KEY_USERNAME] ?: "Guest"
                    val backups = prefs[KEY_BACKUP_COUNT] ?: 0
                    b.tvProfileHeader.text = "Active User: $user | SAF Backups: $backups"
                }
            }
        }

        // 2. Observe Room Database reactively
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeAll().collect { notes ->
                    b.tvOutput.text = "=== Unified Room Records (${notes.size}) ===\n"
                    notes.take(10).forEach { n ->
                        b.tvOutput.append(" • [#${n.id}] ${n.title} [${n.category}]\n")
                    }
                    if (notes.size > 10) {
                        b.tvOutput.append(" ... and ${notes.size - 10} more records\n")
                    }
                }
            }
        }

        // 3. Offline-First Save: Write immediately to Room + enqueue background WorkManager sync
        b.btnSaveLocal.setOnClickListener {
            val title = b.etNoteTitle.text.toString().trim()
            val cat = b.etNoteCategory.text.toString().trim().ifEmpty { "Capstone" }
            if (title.isEmpty()) {
                Toast.makeText(this, "Enter note title", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            lifecycleScope.launch {
                val id = dao.insert(RoomNote(title = title, category = cat, isPinned = true))
                b.etNoteTitle.text.clear()

                val syncRequest = OneTimeWorkRequestBuilder<StorageSyncWorker>()
                    .setConstraints(
                        Constraints.Builder()
                            .setRequiredNetworkType(NetworkType.CONNECTED)
                            .build()
                    )
                    .setInputData(workDataOf(StorageSyncWorker.KEY_SOURCE to "CapstoneNote#$id"))
                    .build()

                WorkManager.getInstance(this@Task11Activity).enqueue(syncRequest)
                Toast.makeText(this@Task11Activity, "Saved #$id locally & queued sync", Toast.LENGTH_SHORT).show()
            }
        }

        // 4. Export Room DB snapshot as JSON via SAF
        b.btnExportSafJson.setOnClickListener {
            exportBackupLauncher.launch("storagelab_capstone_backup.json")
        }

        // 5. Storage Architecture Audit (Inspect sizes across all app directories + free disk space)
        b.btnStorageAudit.setOnClickListener {
            val internalFiles = folderSizeBytes(filesDir)
            val internalCache = folderSizeBytes(cacheDir)
            val databasesDir = folderSizeBytes(getDatabasePath("storagelab_room.db").parentFile)
            val sharedPrefsDir = folderSizeBytes(File(applicationInfo.dataDir, "shared_prefs"))
            val externalFiles = folderSizeBytes(getExternalFilesDir(null))

            val stat = StatFs(filesDir.absolutePath)
            val availMb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024 * 1024)

            show("\n=== StorageLab Disk Footprint Audit ===")
            show(" • internal filesDir   : $internalFiles bytes")
            show(" • internal cacheDir   : $internalCache bytes")
            show(" • SQLite/Room DBs dir : $databasesDir bytes")
            show(" • shared_prefs dir    : $sharedPrefsDir bytes")
            show(" • external filesDir   : $externalFiles bytes")
            show(" • Available Device FS : $availMb MB free")
        }

        // 6. Clean temporary cache files safely without touching persistent Room/DataStore files
        b.btnClearCache.setOnClickListener {
            val deleted = cacheDir.deleteRecursively()
            cacheDir.mkdirs()
            show("\n[Cache Purged] Success=$deleted (Room DB & DataStore preserved)")
        }
    }
}