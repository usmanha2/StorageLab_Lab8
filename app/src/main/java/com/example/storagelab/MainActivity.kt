package com.example.storagelab

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.storagelab.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var b: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)

         b.btnTask2.setOnClickListener { startActivity(Intent(this, Task2Activity::class.java)) }
         b.btnTask3.setOnClickListener { startActivity(Intent(this, Task3Activity::class.java)) }
         b.btnTask4.setOnClickListener { startActivity(Intent(this, Task4Activity::class.java)) }
         b.btnTask5.setOnClickListener { startActivity(Intent(this, Task5Activity::class.java)) }
         b.btnTask6.setOnClickListener { startActivity(Intent(this, Task6Activity::class.java)) }
         b.btnTask7.setOnClickListener { startActivity(Intent(this, Task7Activity::class.java)) }
         b.btnTask8.setOnClickListener { startActivity(Intent(this, Task8Activity::class.java)) }
         b.btnTask9.setOnClickListener { startActivity(Intent(this, Task9Activity::class.java)) }
         b.btnTask10.setOnClickListener { startActivity(Intent(this, Task10Activity::class.java)) }
         b.btnTask11.setOnClickListener { startActivity(Intent(this, Task11Activity::class.java)) }
    }
}