package dev.sayanthrock.batteryrock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlin.math.PI
import kotlin.math.sin

/** Real charger connect/disconnect sounds. Manifest-declared receiver
 *  (ACTION_POWER_CONNECTED/DISCONNECTED are exempt from the implicit
 *  broadcast ban), so it works even when the app is closed. */
class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                if (prefs.chargeSoundEnabled) ChargeSound.play(context, charging = true, goAsync())
                if (prefs.lockScreenAnimEnabled) ChargingScreen.show(context)
            }
            Intent.ACTION_POWER_DISCONNECTED ->
                if (prefs.unplugSoundEnabled) ChargeSound.play(context, charging = false, goAsync())
        }
    }
}

object ChargeSound {
    /** 20% / 100% level alert sound (own audio or default tone). */
    fun playAlert(context: Context, full: Boolean) {
        val prefs = Prefs(context)
        if (!prefs.alarmSoundEnabled) return
        val uri = prefs.alarmToneUri
            ?: if (full) prefs.fullSoundUri else prefs.lowSoundUri
        val volume = prefs.soundVolume.coerceIn(0, 100) / 100f
        if (volume <= 0f) return
        if (uri.isNullOrBlank()) {
            Thread { runCatching { playDefaultTone(full, volume) } }.start()
            return
        }
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
            player.setDataSource(context, Uri.parse(uri))
            player.setVolume(volume, volume)
            player.setOnPreparedListener { it.start() }
            player.setOnCompletionListener { it.release() }
            player.setOnErrorListener { mp, _, _ -> mp.release(); true }
            player.prepareAsync()
        }.onFailure { Thread { runCatching { playDefaultTone(full, volume) } }.start() }
    }

    fun play(context: Context, charging: Boolean, pending: BroadcastReceiver.PendingResult? = null) {
        val prefs = Prefs(context)
        val uri = if (charging) prefs.chargeSoundUri else prefs.unplugSoundUri
        val volume = (prefs.soundVolume.coerceIn(0, 100)) / 100f
        if (volume <= 0f) { pending?.finish(); return }
        if (uri.isNullOrBlank()) {
            Thread {
                runCatching { playDefaultTone(charging, volume) }
                pending?.finish()
            }.start()
            return
        }
        runCatching {
            val player = MediaPlayer()
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            player.setDataSource(context, Uri.parse(uri))
            player.setVolume(volume, volume)
            player.setOnPreparedListener { it.start() }
            player.setOnCompletionListener { it.release(); pending?.finish() }
            player.setOnErrorListener { mp, _, _ -> mp.release(); pending?.finish(); true }
            player.prepareAsync()
            // Safety: never hold the broadcast longer than 15 seconds.
            Thread { Thread.sleep(15_000); runCatching { player.release() }; pending?.finish() }.start()
        }.onFailure {
            Thread { runCatching { playDefaultTone(charging, volume) }; pending?.finish() }.start()
        }
    }

    /** Built-in default: two soft notes, rising for plug-in, falling for unplug. */
    private fun playDefaultTone(charging: Boolean, volume: Float) {
        val sampleRate = 44_100
        val notes = if (charging) listOf(659.25, 880.0) else listOf(880.0, 659.25)
        val noteMs = 220
        val total = sampleRate * noteMs * notes.size / 1000
        val buffer = ShortArray(total)
        notes.forEachIndexed { index, freq ->
            val start = index * sampleRate * noteMs / 1000
            val count = sampleRate * noteMs / 1000
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val envelope = sin(PI * i / count) // fade in/out, no click
                buffer[start + i] =
                    (sin(2 * PI * freq * t) * envelope * volume * Short.MAX_VALUE * 0.7).toInt().toShort()
            }
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
        Thread.sleep((noteMs * notes.size + 100).toLong())
        track.release()
    }
}
