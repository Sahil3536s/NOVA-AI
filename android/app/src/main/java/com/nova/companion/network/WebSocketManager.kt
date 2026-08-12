package com.nova.companion.network

import android.content.Context
import android.os.Build
import com.nova.companion.commands.CommandHandler
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class WebSocketManager(
    private val context: Context,
    private val onStatusChange: (Boolean, String) -> Unit,
    private val onCommandProcessed: (String, Boolean, String) -> Unit
) {
    private var client: OkHttpClient = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    private var webSocket: WebSocket? = null
    private var isConnected = false

    fun connect(serverUrl: String, pairingCode: String) {
        disconnect()

        val request = Request.Builder()
            .url(serverUrl)
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                // Send pairing handshake immediately
                val handshake = JSONObject()
                handshake.put("type", "PAIR_HANDSHAKE")
                handshake.put("pairingCode", pairingCode)
                handshake.put("deviceName", "${Build.MANUFACTURER} ${Build.MODEL}")

                ws.send(handshake.toString())
            }

            override fun onMessage(ws: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    if (json.optString("type") == "PAIR_RESULT") {
                        val success = json.optBoolean("success", false)
                        val msg = json.optString("message", "")
                        isConnected = success
                        onStatusChange(success, if (success) "Connected" else "Pairing Failed: $msg")
                        return
                    }

                    // Process command
                    val result = CommandHandler.handleCommand(context, text)
                    ws.send(result.toJson())
                    onCommandProcessed(result.tool, result.success, result.message)

                } catch (e: Exception) {
                    onCommandProcessed("unknown", false, "Failed to parse command: ${e.message}")
                }
            }

            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) {
                isConnected = false
                onStatusChange(false, "Connection Failed: ${t.message}")
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) {
                isConnected = false
                onStatusChange(false, "Disconnected")
            }
        })
    }

    fun disconnect() {
        try {
            webSocket?.close(1000, "User disconnected")
        } catch (e: Exception) {}
        webSocket = null
        isConnected = false
        onStatusChange(false, "Disconnected")
    }

    fun isCurrentlyConnected(): Boolean = isConnected
}
