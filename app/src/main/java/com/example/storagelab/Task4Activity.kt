package com.example.storagelab

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.storagelab.databinding.ActivityTask4Binding
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

// Top-level singleton DataStore delegate
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_settings")

class Task4Activity : AppCompatActivity() {
    private lateinit var b: ActivityTask4Binding

    companion object {
        val KEY_USERNAME = stringPreferencesKey("username")
        val KEY_COUNT = intPreferencesKey("launch_count")
        val KEY_DARK_MODE = booleanPreferencesKey("dark_mode")
    }

    private fun show(msg: String) {
        b.tvOutput.append(msg + "\n")
        Log.d("LAB", msg)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityTask4Binding.inflate(layoutInflater)
        setContentView(b.root)

        val prefs = getSharedPreferences("lab_prefs", MODE_PRIVATE)

        // --- PART A: SharedPreferences ---
        b.btnSpSave.setOnClickListener {
            val user = b.etUsername.text.toString().ifBlank { "Guest" }
            val count = b.etLaunchCount.text.toString().toIntOrNull() ?: 1
            val dark = b.cbDarkMode.isChecked

            prefs.edit()
                .putString("username", user)
                .putInt("count", count)
                .putBoolean("dark_mode", dark)
                .apply() // Asynchronous write to disk

            show("[SP Saved] user=$user, count=$count, dark=$dark")
        }

        b.btnSpLoad.setOnClickListener {
            val user = prefs.getString("username", "N/A")
            val count = prefs.getInt("count", 0)
            val dark = prefs.getBoolean("dark_mode", false)
            show("[SP Loaded] user=$user, count=$count, dark=$dark")
        }

        b.btnSpClear.setOnClickListener {
            prefs.edit().clear().apply()
            show("[SP Cleared] All keys removed")
        }

        // --- PART B: Jetpack Preferences DataStore (Reactive Flow) ---
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dataStore.data.map { settings ->
                    val u = settings[KEY_USERNAME] ?: "Guest"
                    val c = settings[KEY_COUNT] ?: 0
                    val d = settings[KEY_DARK_MODE] ?: false
                    "user=$u, count=$c, dark=$d"
                }.collect { summary ->
                    show("[DataStore Flow Update] $summary")
                }
            }
        }

        b.btnDsSave.setOnClickListener {
            val user = b.etUsername.text.toString().ifBlank { "Guest" }
            val count = b.etLaunchCount.text.toString().toIntOrNull() ?: 1
            val dark = b.cbDarkMode.isChecked

            lifecycleScope.launch {
                dataStore.edit { settings ->
                    settings[KEY_USERNAME] = user
                    settings[KEY_COUNT] = count
                    settings[KEY_DARK_MODE] = dark
                }
            }
        }

        b.btnDsIncrement.setOnClickListener {
            lifecycleScope.launch {
                dataStore.edit { settings ->
                    val current = settings[KEY_COUNT] ?: 0
                    settings[KEY_COUNT] = current + 1
                }
            }
        }

        b.btnDsClear.setOnClickListener {
            lifecycleScope.launch {
                dataStore.edit { it.clear() }
            }
        }
    }
}