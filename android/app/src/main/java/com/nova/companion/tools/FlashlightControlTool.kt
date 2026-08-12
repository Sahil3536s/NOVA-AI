package com.nova.companion.tools

import android.content.Context
import android.hardware.camera2.CameraManager

object FlashlightControlTool {
    fun execute(context: Context, enabled: Boolean): Pair<Boolean, String> {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val cameraId = cameraManager.cameraIdList[0]

            cameraManager.setTorchMode(cameraId, enabled)
            val statusStr = if (enabled) "on" else "off"
            Pair(true, "Flashlight turned $statusStr")
        } catch (e: Exception) {
            Pair(false, "NOVA Companion doesn't have permission or hardware support to control the flashlight: ${e.message}")
        }
    }
}
