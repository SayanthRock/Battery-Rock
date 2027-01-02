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
import kotlin.math.exp
import kotlin.math.sin

/** Real charger connect/disconnect sounds. Manifest-declared receiver
 *  (ACTION_POWER_CONNECTED/DISCONNECTED are exempt from the implicit
 *  broadcast ban), so it works even when the app is closed. */
class PowerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        CrashLog.guard(context, "PowerReceiver") { onReceiveInternal(context, intent) }
    }

    private fun onReceiveInternal(context: Context, intent: Intent) {
        val prefs = Prefs(context)
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> {
                if (prefs.chargeSoundEnabled) ChargeSound.play(context, charging = true, goAsync())
                if (prefs.voiceAlertEnabled) VoiceAlert.speakEvent(context, VoiceAlert.Event.CHARGING)
                if (prefs.lockScreenAnimEnabled) ChargingScreen.show(context)
            }
            Intent.ACTION_POWER_DISCONNECTED -> {
                if (prefs.unplugSoundEnabled) ChargeSound.play(context, charging = false, goAsync())
                if (prefs.voiceAlertEnabled) VoiceAlert.speakEvent(context, VoiceAlert.Event.UNPLUGGED)
            }
        }
    }
}

/** Real voice alerts using the phone's text-to-speech engine. If the
 *  chosen language voice is not installed on the phone, the engine's
 *  default voice is used — nothing is faked. */
object VoiceAlert {
    enum class Event { CHARGING, UNPLUGGED, LOW, FULL, TEST }

    val languages = listOf("Malayalam", "English", "Hindi", "Tamil", "System")

    private fun localeFor(language: String): java.util.Locale? = when (language) {
        "Malayalam" -> java.util.Locale("ml", "IN")
        "English" -> java.util.Locale("en", "IN")
        "Hindi" -> java.util.Locale("hi", "IN")
        "Tamil" -> java.util.Locale("ta", "IN")
        else -> null // System default
    }

    private fun message(language: String, event: Event, level: Int?): String {
        val pct = level?.toString() ?: ""
        return when (language) {
            "Malayalam" -> when (event) {
                Event.CHARGING -> "ചാർജിംഗ് തുടങ്ങി. ബാറ്ററി $pct ശതമാനം."
                Event.UNPLUGGED -> "ചാർജർ ഊരി. ബാറ്ററി $pct ശതമാനം."
                Event.LOW -> "ബാറ്ററി കുറവാണ്, $pct ശതമാനം. ചാർജ് ചെയ്യൂ."
                Event.FULL -> "ബാറ്ററി നിറഞ്ഞു, $pct ശതമാനം. ചാർജർ ഊരാം."
                Event.TEST -> "Battery-Rock voice alert പ്രവർത്തിക്കുന്നു. ബാറ്ററി $pct ശതമാനം."
            }
            "Hindi" -> when (event) {
                Event.CHARGING -> "चार्जिंग शुरू हुई। बैटरी $pct प्रतिशत।"
                Event.UNPLUGGED -> "चार्जर हटाया गया। बैटरी $pct प्रतिशत।"
                Event.LOW -> "बैटरी कम है, $pct प्रतिशत। कृपया चार्ज करें।"
                Event.FULL -> "बैटरी भर गई, $pct प्रतिशत। चार्जर हटा सकते हैं।"
                Event.TEST -> "Battery-Rock voice alert काम कर रहा है। बैटरी $pct प्रतिशत।"
            }
            "Tamil" -> when (event) {
                Event.CHARGING -> "சார்ஜிங் தொடங்கியது. பேட்டரி $pct சதவீதம்."
                Event.UNPLUGGED -> "சார்ஜர் அகற்றப்பட்டது. பேட்டரி $pct சதவீதம்."
                Event.LOW -> "பேட்டரி குறைவாக உள்ளது, $pct சதவீதம். சார்ஜ் செய்யவும்."
                Event.FULL -> "பேட்டரி நிறைந்தது, $pct சதவீதம். சார்ஜரை அகற்றலாம்."
                Event.TEST -> "Battery-Rock voice alert வேலை செய்கிறது. பேட்டரி $pct சதவீதம்."
            }
            else -> when (event) {
                Event.CHARGING -> "Charging started. Battery $pct percent."
                Event.UNPLUGGED -> "Charger unplugged. Battery $pct percent."
                Event.LOW -> "Battery low, $pct percent. Please charge."
                Event.FULL -> "Battery full, $pct percent. You can unplug."
                Event.TEST -> "Battery-Rock voice alert is working. Battery $pct percent."
            }
        }
    }

    fun speakEvent(context: Context, event: Event) {
        val prefs = Prefs(context)
        if (!prefs.voiceAlertEnabled && event != Event.TEST) return
        val level = BatterySnapshot.read(context).levelPercent
        val language = prefs.voiceAlertLanguage
        val text = message(language, event, level)
        val volume = prefs.soundVolume.coerceIn(0, 100) / 100f
        val appContext = context.applicationContext
        var tts: android.speech.tts.TextToSpeech? = null
        tts = runCatching { android.speech.tts.TextToSpeech(appContext) { status ->
            if (status != android.speech.tts.TextToSpeech.SUCCESS) {
                runCatching { tts?.shutdown() }
                return@TextToSpeech
            }
            runCatching {
                localeFor(language)?.let { locale ->
                    val result = tts?.setLanguage(locale)
                    if (result == android.speech.tts.TextToSpeech.LANG_MISSING_DATA ||
                        result == android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED
                    ) {
                        // Voice not installed: fall back to the engine default.
                        tts?.language = java.util.Locale.getDefault()
                    }
                }
                tts?.setOnUtteranceProgressListener(
                    object : android.speech.tts.UtteranceProgressListener() {
                        override fun onStart(id: String?) {}
                        override fun onDone(id: String?) { runCatching { tts?.shutdown() } }
                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) { runCatching { tts?.shutdown() } }
                    })
                val params = android.os.Bundle().apply {
                    putFloat(android.speech.tts.TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
                }
                tts?.speak(text, android.speech.tts.TextToSpeech.QUEUE_FLUSH, params, "battery-rock-voice")
            }.onFailure { runCatching { tts?.shutdown() } }
        } }.onFailure { CrashLog.record(context, "VoiceAlert.tts", it) }.getOrNull()
    }
}

object ChargeSound {

    /** One synthesized note: frequency, start offset and length in ms. */
    data class Note(val freq: Double, val startMs: Int, val durMs: Int, val gain: Double = 1.0)

    enum class Voice { SOFT, BELL, WARM, SPARKLE }

    /** A built-in preset. All tones are synthesized in code (no audio
     *  files, nothing copyrighted). Charging notes rise, unplug notes
     *  fall, so the two events are easy to tell apart by ear. */
    data class SoundPreset(
        val id: String,
        val chargeName: String,
        val unplugName: String,
        val voice: Voice,
        val chargeNotes: List<Note>,
        val unplugNotes: List<Note>
    ) {
        fun name(charging: Boolean) = if (charging) chargeName else unplugName
        fun notes(charging: Boolean) = if (charging) chargeNotes else unplugNotes
    }

    private fun n(freq: Double, startMs: Int, durMs: Int, gain: Double = 1.0) =
        Note(freq, startMs, durMs, gain)

    val presets: List<SoundPreset> = listOf(
        SoundPreset(
            "aurora", "Aurora Rise", "Aurora Fall", Voice.SOFT,
            listOf(n(659.25, 0, 300), n(880.0, 190, 420)),
            listOf(n(880.0, 0, 300), n(659.25, 190, 420))
        ),
        SoundPreset(
            "crystal", "Crystal Bell", "Crystal Bell", Voice.BELL,
            listOf(n(1046.50, 0, 750, 0.8), n(1318.51, 150, 750, 0.85), n(1567.98, 300, 950, 0.9)),
            listOf(n(1567.98, 0, 750, 0.8), n(1318.51, 150, 750, 0.85), n(1046.50, 300, 950, 0.9))
        ),
        SoundPreset(
            "chime", "Soft Chime", "Soft Chime", Voice.BELL,
            listOf(n(783.99, 0, 800, 0.7), n(1046.50, 170, 800, 0.75), n(1318.51, 340, 1000, 0.8)),
            listOf(n(1318.51, 0, 800, 0.7), n(1046.50, 170, 800, 0.75), n(783.99, 340, 1000, 0.8))
        ),
        SoundPreset(
            "bloom", "Power Bloom", "Power Bloom", Voice.WARM,
            listOf(
                n(523.25, 0, 520, 0.85), n(659.25, 150, 520, 0.85),
                n(783.99, 300, 520, 0.9), n(1046.50, 450, 760, 0.95)
            ),
            listOf(
                n(1046.50, 0, 520, 0.85), n(783.99, 150, 520, 0.85),
                n(659.25, 300, 520, 0.9), n(523.25, 450, 760, 0.95)
            )
        ),
        SoundPreset(
            "wave", "Gentle Wave", "Gentle Wave", Voice.SOFT,
            listOf(n(440.0, 0, 460, 0.8), n(659.25, 210, 460, 0.85), n(880.0, 420, 620, 0.9)),
            listOf(n(880.0, 0, 460, 0.8), n(659.25, 210, 460, 0.85), n(440.0, 420, 620, 0.9))
        ),
        SoundPreset(
            "sparkle", "Sparkle", "Sparkle", Voice.SPARKLE,
            listOf(
                n(880.0, 0, 340, 0.75), n(1108.73, 115, 340, 0.8),
                n(1318.51, 230, 340, 0.85), n(1760.0, 345, 640, 0.9)
            ),
            listOf(
                n(1760.0, 0, 340, 0.75), n(1318.51, 115, 340, 0.8),
                n(1108.73, 230, 340, 0.85), n(880.0, 345, 640, 0.9)
            )
        ),
        SoundPreset(
            "deep", "Deep Charge", "Deep Calm", Voice.WARM,
            listOf(
                n(261.63, 0, 560, 0.95), n(392.0, 180, 560, 0.9),
                n(523.25, 360, 560, 0.9), n(659.25, 540, 780, 0.9)
            ),
            listOf(
                n(659.25, 0, 560, 0.9), n(523.25, 180, 560, 0.9),
                n(392.0, 360, 560, 0.9), n(261.63, 540, 780, 0.95)
            )
        ),
        SoundPreset(
            "glow", "Morning Glow", "Evening Glow", Voice.WARM,
            listOf(
                n(587.33, 0, 500, 0.85), n(739.99, 160, 500, 0.85),
                n(880.0, 320, 500, 0.9), n(1174.66, 480, 800, 0.95)
            ),
            listOf(
                n(1174.66, 0, 500, 0.85), n(880.0, 160, 500, 0.85),
                n(739.99, 320, 500, 0.9), n(587.33, 480, 800, 0.95)
            )
        )
    )

    fun preset(id: String?): SoundPreset =
        presets.firstOrNull { it.id == id } ?: presets.first()

    /** Preview a built-in preset at the saved volume (Settings chips). */
    fun playPreset(context: Context, charging: Boolean, presetId: String) {
        val volume = Prefs(context).soundVolume.coerceIn(0, 100) / 100f
        if (volume <= 0f) return
        Thread { runCatching { playPresetTone(preset(presetId), charging, volume) } }.start()
    }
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
            val selected = preset(if (charging) prefs.chargeSoundPreset else prefs.unplugSoundPreset)
            Thread {
                runCatching { playPresetTone(selected, charging, volume) }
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

    /** Level-alert fallback: the Aurora preset, rising for full. */
    private fun playDefaultTone(charging: Boolean, volume: Float) =
        playPresetTone(preset("aurora"), charging, volume)

    /** Synthesize a preset: overlapping notes with harmonics per voice,
     *  a short attack and a smooth exponential decay — no clicks, no
     *  harsh edges. Rendered fresh each play, so volume is exact. */
    private fun playPresetTone(preset: SoundPreset, charging: Boolean, volume: Float) {
        val sampleRate = 44_100
        val notes = preset.notes(charging)
        val totalMs = notes.maxOf { it.startMs + it.durMs } + 60
        val total = sampleRate * totalMs / 1000
        val mix = DoubleArray(total)
        // (harmonic ratio, relative gain, extra decay) per voice.
        val harmonics = when (preset.voice) {
            Voice.SOFT -> listOf(Triple(1.0, 1.0, 1.0), Triple(2.0, 0.18, 1.6))
            Voice.BELL -> listOf(
                Triple(1.0, 1.0, 1.0), Triple(2.76, 0.42, 2.2), Triple(5.40, 0.16, 3.4)
            )
            Voice.WARM -> listOf(
                Triple(1.0, 1.0, 1.0), Triple(2.0, 0.45, 1.5), Triple(3.0, 0.20, 2.1)
            )
            Voice.SPARKLE -> listOf(
                Triple(1.0, 1.0, 1.0), Triple(2.0, 0.55, 1.8),
                Triple(3.0, 0.28, 2.6), Triple(4.0, 0.14, 3.4)
            )
        }
        val harmonicSum = harmonics.sumOf { it.second }
        for (note in notes) {
            val start = sampleRate * note.startMs / 1000
            val count = sampleRate * note.durMs / 1000
            val attack = (sampleRate * 0.008).toInt().coerceAtLeast(1)
            for (i in 0 until count) {
                val idx = start + i
                if (idx >= total) break
                val t = i.toDouble() / sampleRate
                val attackGain = if (i < attack) i.toDouble() / attack else 1.0
                val decay = exp(-3.2 * i.toDouble() / count)
                var sample = 0.0
                for ((ratio, gain, extraDecay) in harmonics) {
                    sample += gain * exp(-3.2 * (extraDecay - 1.0) * i.toDouble() / count) *
                        sin(2 * PI * note.freq * ratio * t)
                }
                mix[idx] += sample / harmonicSum * note.gain * attackGain * decay
            }
        }
        val peak = mix.maxOfOrNull { kotlin.math.abs(it) } ?: 0.0
        val scale = if (peak > 0.85) 0.85 / peak else 1.0
        val buffer = ShortArray(total) { i ->
            (mix[i] * scale * volume * Short.MAX_VALUE * 0.85).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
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
        Thread.sleep((totalMs + 100).toLong())
        track.release()
    }
}
