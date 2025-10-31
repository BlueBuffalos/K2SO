package com.k2so.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.k2so.app.R
import com.k2so.app.voice.K2ForegroundService

class MainActivity : ComponentActivity() {
    private lateinit var tvLog: TextView

    private val requestAudioPerm =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startServiceInternal()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnStart = findViewById<Button>(R.id.btnStart)
        val btnStop = findViewById<Button>(R.id.btnStop)
        tvLog = findViewById(R.id.tvLog)

        btnStart.setOnClickListener { ensurePermissionAndStart() }
        btnStop.setOnClickListener { stopService(Intent(this, K2ForegroundService::class.java)) }

        // Auto-start for convenience if permission already granted
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED) {
            startServiceInternal()
        }
    }

    private fun ensurePermissionAndStart() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            == PackageManager.PERMISSION_GRANTED) {
            startServiceInternal()
        } else {
            requestAudioPerm.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startServiceInternal() {
        val i = Intent(this, K2ForegroundService::class.java)
        ContextCompat.startForegroundService(this, i)
        tvLog.append("\nService requested to start...")
    }
}