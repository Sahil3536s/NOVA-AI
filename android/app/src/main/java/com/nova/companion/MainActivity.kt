package com.nova.companion

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.nova.companion.network.WebSocketManager
import java.util.concurrent.ThreadLocalRandom

class MainActivity : AppCompatActivity() {

    private lateinit var statusTv: TextView
    private lateinit var deviceTv: TextView
    private lateinit var pairingCodeTv: TextView
    private lateinit var serverUrlEt: EditText
    private lateinit var connectBtn: Button
    private lateinit var lastCommandTv: TextView
    private lateinit var lastResultTv: TextView

    private lateinit var webSocketManager: WebSocketManager
    private var generatedPairingCode: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusTv = findViewById(R.id.tvStatus)
        deviceTv = findViewById(R.id.tvDeviceName)
        pairingCodeTv = findViewById(R.id.tvPairingCode)
        serverUrlEt = findViewById(R.id.etServerUrl)
        connectBtn = findViewById(R.id.btnConnect)
        lastCommandTv = findViewById(R.id.tvLastCommand)
        lastResultTv = findViewById(R.id.tvLastResult)

        deviceTv.text = "Device: ${Build.MANUFACTURER} ${Build.MODEL}"

        // Generate 6-digit pairing code on start
        generatedPairingCode = String.format("%06d", ThreadLocalRandom.current().nextInt(100000, 999999))
        pairingCodeTv.text = "Pairing Code: $generatedPairingCode"

        webSocketManager = WebSocketManager(
            context = this,
            onStatusChange = { isConnected, message ->
                runOnUiThread {
                    if (isConnected) {
                        statusTv.text = "● Connected to NOVA"
                        statusTv.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark))
                        connectBtn.text = "Disconnect"
                    } else {
                        statusTv.text = "○ Disconnected ($message)"
                        statusTv.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark))
                        connectBtn.text = "Connect"
                    }
                }
            },
            onCommandProcessed = { tool, success, resultMsg ->
                runOnUiThread {
                    lastCommandTv.text = "Last command: $tool"
                    lastResultTv.text = "Last result: ${if (success) "SUCCESS" else "FAILURE"} - $resultMsg"
                }
            }
        )

        connectBtn.setOnClickListener {
            if (webSocketManager.isCurrentlyConnected()) {
                webSocketManager.disconnect()
            } else {
                val url = serverUrlEt.text.toString().trim()
                if (url.isEmpty()) {
                    Toast.makeText(this, "Enter valid WebSocket URL", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                webSocketManager.connect(url, generatedPairingCode)
            }
        }

        checkPermissions()
    }

    private void checkPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CAMERA)
        }

        if (permissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissions.toTypedArray(), 101)
        }
    }
}
