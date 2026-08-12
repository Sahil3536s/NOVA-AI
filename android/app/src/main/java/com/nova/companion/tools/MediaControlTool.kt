package com.nova.companion.tools

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

object MediaControlTool {
    fun execute(context: Context, action: String): Pair<Boolean, String> {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val keyCode = if (action.lowercase() == "play") KeyEvent.KEYCODE_MEDIA_PLAY else KeyEvent.KEYCODE_MEDIA_PAUSE

            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))

            Pair(true, "Media action '$action' executed")
        } catch (e: Exception) {
            Pair(false, "Failed to control media: ${e.message}")
        }
    }
}
