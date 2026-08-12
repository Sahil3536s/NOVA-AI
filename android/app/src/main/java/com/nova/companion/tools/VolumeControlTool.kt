package com.nova.companion.tools

import android.content.Context
import android.media.AudioManager

object VolumeControlTool {
    fun execute(context: Context, levelPercent: Int): Pair<Boolean, String> {
        return try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val targetVolume = (levelPercent / 100.0 * maxVolume).toInt()

            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, AudioManager.FLAG_SHOW_UI)
            Pair(true, "Media volume set to $levelPercent%")
        } catch (e: Exception) {
            Pair(false, "Failed to set volume: ${e.message}")
        }
    }
}
