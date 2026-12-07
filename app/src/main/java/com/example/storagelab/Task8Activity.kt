package com.example.storagelab

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityTask8Binding
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.File

data class CourseRecord(
    val code: String,
    val name: String,
    val credits: Int
)

class Task8Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask8Binding
    private val courseList = mutableListOf<CourseRecord>()
    private var lastJsonString: String = ""

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    // Serialize Kotlin List -> Pretty JSON String
    private fun serializeCourses(list: List<CourseRecord>): String {
        val root = JSONObject()
        root.put("schema_version", 1)
        root.put("exported_at", System.currentTimeMillis())

        val arr = JSONArray()
        for (item in list) {
            val obj = JSONObject().apply {
                put("code", item.code)
                put("name", item.name)
                put("credits", item.credits)
            }
            arr.put(obj)
        }
        root.put("courses", arr)
        return root.toString(2) // Indent 2 spaces for readability
    }

    // Deserialize JSON String -> Kotlin List (with defensive parsing)
    private fun deserializeCourses(jsonText: String): List<CourseRecord> {
        val parsed = mutableListOf<CourseRecord>()
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("courses")

        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val code = obj.getString("code")
            val name = obj.getString("name")
            // optInt provides safe fallback if optional field is missing
            val credits = obj.optInt("credits", 3)
            parsed.add(CourseRecord(code, name, credits))
        }
        return parsed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask8Binding.inflate(layoutInflater)
        setContentView(b.root)

        // Pre-populate sample item
        courseList.add(CourseRecord("CSF3403", "Mobile Application Development", 3))
        show("Initial list has ${courseList.size} item(s).")

        b.btnAddCourse.setOnClickListener {
            val code = b.etCourseCode.text.toString().trim()
            val name = b.etCourseName.text.toString().trim()
            val credits = b.etCredits.text.toString().toIntOrNull() ?: 3

            if (code.isEmpty() || name.isEmpty()) {
                Toast.makeText(this, "Enter code and name", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            courseList.add(CourseRecord(code, name, credits))
            show("Added: $code - $name ($credits cr). Total = ${courseList.size}")
            b.etCourseCode.text.clear()
            b.etCourseName.text.clear()
            b.etCredits.text.clear()
        }

        b.btnSerialize.setOnClickListener {
            lastJsonString = serializeCourses(courseList)
            show("\n--- Serialized JSON ---\n$lastJsonString")
        }

        b.btnSaveJsonFile.setOnClickListener {
            lastJsonString = serializeCourses(courseList)
            val backupFile = File(filesDir, "courses_backup.json")
            backupFile.writeText(lastJsonString)
            show("\nSaved JSON backup to:\n${backupFile.absolutePath} (${backupFile.length()} bytes)")
        }

        b.btnLoadJsonFile.setOnClickListener {
            val backupFile = File(filesDir, "courses_backup.json")
            if (!backupFile.exists()) {
                show("\nError: courses_backup.json not found. Click 'Save File' first.")
                return@setOnClickListener
            }
            try {
                val raw = backupFile.readText()
                val restored = deserializeCourses(raw)
                courseList.clear()
                courseList.addAll(restored)
                show("\n--- Restored ${restored.size} Course(s) from File ---")
                restored.forEach { show(" • ${it.code}: ${it.name} [${it.credits} cr]") }
            } catch (e: JSONException) {
                show("\nJSON Parse Error: ${e.message}")
            }
        }

        // Modify/Investigate: Defensive handling of corrupted/malformed JSON
        b.btnTestMalformed.setOnClickListener {
            val brokenJson = """{ "schema_version": 1, "courses": [ { "code": "ERR101" } """ // Missing closing brackets & "name"
            try {
                deserializeCourses(brokenJson)
            } catch (e: JSONException) {
                show("\n[Caught JSONException Safely] ${e.message}")
            }
        }

        b.btnClearList.setOnClickListener {
            courseList.clear()
            b.tvOutput.text = "In-memory list cleared (0 items).\n"
        }
    }
}