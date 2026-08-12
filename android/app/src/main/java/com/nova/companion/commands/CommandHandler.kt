package com.nova.companion.commands

import android.content.Context
import com.nova.companion.security.AndroidSecurityValidator
import com.nova.companion.tools.AppOpenerTool
import com.nova.companion.tools.FlashlightControlTool
import com.nova.companion.tools.MediaControlTool
import com.nova.companion.tools.VolumeControlTool

object CommandHandler {

    fun handleCommand(context: Context, commandStr: String): AndroidCommandResultData {
        val cmd = AndroidCommandData.fromJson(commandStr)
            ?: return AndroidCommandResultData("unknown", false, "unknown", "Malformed command JSON")

        // Security check
        val (isValid, validationError) = AndroidSecurityValidator.validateCommand(cmd)
        if (!isValid) {
            return AndroidCommandResultData(cmd.id, false, cmd.tool, validationError)
        }

        // Execute tool
        val (success, message) = when (cmd.tool) {
            "open_app" -> {
                val pkg = cmd.arguments["package"] ?: ""
                AppOpenerTool.execute(context, pkg)
            }
            "set_media_volume" -> {
                val level = cmd.arguments["level"]?.toIntOrNull() ?: 50
                VolumeControlTool.execute(context, level)
            }
            "media_play_pause" -> {
                val action = cmd.arguments["action"] ?: "play"
                MediaControlTool.execute(context, action)
            }
            "flashlight" -> {
                val enabled = cmd.arguments["enabled"]?.toBoolean() ?: false
                FlashlightControlTool.execute(context, enabled)
            }
            else -> Pair(false, "Unregistered tool")
        }

        return AndroidCommandResultData(cmd.id, success, cmd.tool, message)
    }
}
