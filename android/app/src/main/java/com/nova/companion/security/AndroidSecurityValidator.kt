package com.nova.companion.security

import com.nova.companion.commands.AndroidCommandData

/**
 * Security Validator on the Android Companion application.
 *
 * Double-layer Security Check:
 * - Checks command expiration timestamp.
 * - Enforces application package allowlist.
 * - Rejects unknown or unauthorized tools.
 */
object AndroidSecurityValidator {

    private val allowedPackages = setOf(
        "com.google.android.youtube",
        "com.android.chrome",
        "com.google.android.calculator",
        "com.android.calculator2",
        "com.google.android.deskclock",
        "com.android.deskclock",
        "com.spotify.music"
    )

    private val allowedTools = setOf(
        "open_app",
        "set_media_volume",
        "media_play_pause",
        "flashlight"
    )

    fun validateCommand(cmd: AndroidCommandData): Pair<Boolean, String> {
        // 1. Check expiration
        val now = System.currentTimeMillis()
        if (cmd.expiresAt > 0 && now > cmd.expiresAt) {
            return Pair(false, "Command expired on device")
        }

        // 2. Check registered tool
        if (!allowedTools.contains(cmd.tool)) {
            return Pair(false, "Tool '${cmd.tool}' is not an authorized Android tool")
        }

        // 3. Tool specific checks
        if (cmd.tool == "open_app") {
            val pkg = cmd.arguments["package"] ?: return Pair(false, "Missing package argument")
            if (!allowedPackages.contains(pkg.lowercase())) {
                return Pair(false, "Application '$pkg' is not in NOVA's approved application allowlist")
            }
        }

        if (cmd.tool == "set_media_volume") {
            val levelStr = cmd.arguments["level"] ?: return Pair(false, "Missing level argument")
            val level = levelStr.toIntOrNull() ?: return Pair(false, "Invalid volume format")
            if (level < 0 || level > 100) {
                return Pair(false, "Volume level must be between 0 and 100")
            }
        }

        if (cmd.tool == "media_play_pause") {
            val action = cmd.arguments["action"]?.lowercase()
            if (action != "play" && action != "pause") {
                return Pair(false, "Invalid media action")
            }
        }

        return Pair(true, "OK")
    }
}
