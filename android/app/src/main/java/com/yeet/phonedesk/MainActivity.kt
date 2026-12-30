package com.yeet.phonedesk

import android.Manifest
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts

class MainActivity : ComponentActivity() {
    private lateinit var hostInput: EditText

    private val projection = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { r ->
        if (r.resultCode == RESULT_OK) {
            startForegroundService(
                Intent(this, AudioService::class.java)
                    .putExtra("code", r.resultCode)
                    .putExtra("data", r.data)
                    .putExtra("host", hostInput.text.toString().trim())
            )
            finish()
        }
    }

    private val perms = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] != true ||
            (Build.VERSION.SDK_INT >= 37 &&
                results[Manifest.permission.ACCESS_LOCAL_NETWORK] != true)
        ) {
            Toast.makeText(this, "Allow audio and local network access to connect.", Toast.LENGTH_LONG).show()
            return@registerForActivityResult
        }
        val mpm = getSystemService(MediaProjectionManager::class.java)
        projection.launch(mpm.createScreenCaptureIntent())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("yeet", Context.MODE_PRIVATE)
        val pad = (24 * resources.displayMetrics.density).toInt()

        val label = TextView(this).apply { text = "PC address" }
        hostInput = EditText(this).apply {
            hint = "e.g. 10.143.72.39"
            setText(prefs.getString("host", ""))
            setSingleLine()
        }
        val start = Button(this).apply {
            text = "Start"
            setOnClickListener {
                val host = hostInput.text.toString().trim()
                if (host.isEmpty()) {
                    hostInput.error = "Enter the PC address"
                    return@setOnClickListener
                }
                prefs.edit().putString("host", host).apply()
                val needed = mutableListOf(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= 33) {
                    needed.add(Manifest.permission.POST_NOTIFICATIONS)
                }
                if (Build.VERSION.SDK_INT >= 37) {
                    needed.add(Manifest.permission.ACCESS_LOCAL_NETWORK)
                }
                perms.launch(needed.toTypedArray())
            }
        }

        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad * 3, pad, pad)
            addView(label)
            addView(hostInput)
            addView(start)
        })
    }
}