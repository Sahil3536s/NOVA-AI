package com.nova.companion.tools

import android.content.Context
import android.content.Intent

object AppOpenerTool {
    fun execute(context: Context, packageName: String): Pair<Boolean, String> {
        return try {
            val pm = context.packageManager
            val intent: Intent? = pm.getLaunchIntentForPackage(packageName)

            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Pair(true, "Application opened successfully")
            } else {
                Pair(false, "Application is not installed or unavailable on this device")
            }
        } catch (e: Exception) {
            Pair(false, "Failed to open app: ${e.message}")
        }
    }
}
