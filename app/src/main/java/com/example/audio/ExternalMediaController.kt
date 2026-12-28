package com.example.audio

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import android.view.KeyEvent
import kotlin.math.abs

/**
 * Manages real coexistence and audio integration with external music apps such as
 * YouTube, YouTube Music, and Spotify:
 * 1. Media transport keys (Play/Pause/Next/Prev) via AudioManager.dispatchMediaKeyEvent
 * 2. Device STREAM_MUSIC volume control & live isMusicActive detection
 * 3. Safe quick-launch intents for YouTube / YouTube Music / system music apps
 * 4. Optional Global Output 3-band Equalizer (audiofx.Equalizer on session 0) when supported
 * 5. Built-in Local Audio File player (MediaPlayer + dedicated session 3-band Equalizer)
 */
class ExternalMediaController(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    // Optional global system output EQ (session 0) for shaping YouTube/Spotify audio
    private var globalEqualizer: Equalizer? = null

    // Built-in local audio file player + its dedicated audiofx.Equalizer
    private var mediaPlayer: MediaPlayer? = null
    private var localEqualizer: Equalizer? = null
    private var pendingLocalEq: ChannelEqState = ChannelEqState()

    fun isExternalMusicActive(): Boolean = audioManager.isMusicActive

    fun getMediaVolumeFraction(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return cur.toFloat() / max.toFloat()
    }

    fun setMediaVolumeFraction(fraction: Float) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun sendMediaKey(keyCode: Int) {
        val now = SystemClock.uptimeMillis()
        val down = KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0)
        val up = KeyEvent(now, now + 20, KeyEvent.ACTION_UP, keyCode, 0)
        runCatching {
            audioManager.dispatchMediaKeyEvent(down)
            audioManager.dispatchMediaKeyEvent(up)
        }
    }

    fun openYouTube(): Boolean = launchAppOrUrl(
        packageName = "com.google.android.youtube",
        fallbackUrl = "https://www.youtube.com",
    )

    fun openYouTubeMusic(): Boolean = launchAppOrUrl(
        packageName = "com.google.android.apps.youtube.music",
        fallbackUrl = "https://music.youtube.com",
    )

    fun openSystemMusicApp(): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MUSIC)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: Throwable) {
            false
        }
    }

    private fun launchAppOrUrl(packageName: String, fallbackUrl: String): Boolean {
        return try {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                true
            } else {
                val web = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(web)
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Enables or disables system-wide global Equalizer (session 0) so users can apply
     * 3-band EQ (Low/Mid/High) directly to YouTube/Spotify output when supported by OS/hardware.
     */
    fun setGlobalEqEnabled(enabled: Boolean, eq: ChannelEqState): Pair<Boolean, String> {
        if (!enabled) {
            releaseGlobalEq()
            return true to "EQ sistem global dinonaktifkan."
        }
        return try {
            if (globalEqualizer == null) {
                globalEqualizer = Equalizer(0, 0)
            }
            globalEqualizer?.enabled = true
            applyThreeBandToAndroidEq(globalEqualizer!!, eq)
            true to "EQ sistem global aktif pada output media (YouTube / Spotify)."
        } catch (_: Throwable) {
            releaseGlobalEq()
            false to "Perangkat ini membatasi EQ global (session 0). Gunakan Pemutar File Lokal di bawah untuk EQ 3-band penuh."
        }
    }

    fun updateGlobalEq(eq: ChannelEqState) {
        val gEq = globalEqualizer ?: return
        runCatching {
            gEq.enabled = !eq.bypassed
            applyThreeBandToAndroidEq(gEq, eq)
        }
    }

    private fun releaseGlobalEq() {
        runCatching {
            globalEqualizer?.enabled = false
            globalEqualizer?.release()
        }
        globalEqualizer = null
    }

    /**
     * Loads a local audio file picked via zero-permission OpenDocument (audio MIME) into
     * a real MediaPlayer with its own attached 3-band Equalizer (audioSessionId).
     */
    fun loadLocalTrack(
        uri: Uri,
        initialEq: ChannelEqState,
        onPrepared: (title: String, durationMs: Int, eqSupported: Boolean) -> Unit,
        onCompleted: () -> Unit,
        onError: (String) -> Unit,
    ) {
        releaseLocalPlayer()
        pendingLocalEq = initialEq
        val title = queryDisplayName(uri) ?: "Trek Audio Lokal"

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnPreparedListener { player ->
                    val eqOk = attachLocalEqualizer(player.audioSessionId, pendingLocalEq)
                    player.start()
                    onPrepared(title, player.duration.coerceAtLeast(0), eqOk)
                }
                setOnCompletionListener {
                    onCompleted()
                }
                setOnErrorListener { _, _, _ ->
                    onError("Format file audio tidak dapat diputar di perangkat ini.")
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Throwable) {
            onError("Gagal memuat file audio. Pastikan file masih tersedia.")
        }
    }

    private fun attachLocalEqualizer(sessionId: Int, eq: ChannelEqState): Boolean {
        return try {
            val androidEq = Equalizer(0, sessionId)
            androidEq.enabled = !eq.bypassed
            applyThreeBandToAndroidEq(androidEq, eq)
            localEqualizer = androidEq
            true
        } catch (_: Throwable) {
            localEqualizer = null
            false
        }
    }

    fun toggleLocalPlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                false
            } else {
                mp.start()
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    fun seekLocalTo(positionMs: Int) {
        runCatching {
            mediaPlayer?.seekTo(positionMs.coerceAtLeast(0))
        }
    }

    fun getLocalPositionMs(): Int = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)

    fun isLocalPlaying(): Boolean = runCatching { mediaPlayer?.isPlaying ?: false }.getOrDefault(false)

    fun updateLocalEq(eq: ChannelEqState) {
        pendingLocalEq = eq
        val androidEq = localEqualizer ?: return
        runCatching {
            androidEq.enabled = !eq.bypassed
            applyThreeBandToAndroidEq(androidEq, eq)
        }
    }

    /**
     * Maps our 3-band EQ (LOW ~100Hz, MID ~1.2kHz, HIGH ~10kHz, -15..+15 dB) smoothly across
     * every band reported by Android's hardware/software Equalizer (typically 5 or more bands).
     */
    private fun applyThreeBandToAndroidEq(androidEq: Equalizer, eq: ChannelEqState) {
        val range = androidEq.bandLevelRange // [minMillibels, maxMillibels]
        val minMb = range[0].toInt()
        val maxMb = range[1].toInt()
        val count = androidEq.numberOfBands.toInt()

        for (i in 0 until count) {
            val band = i.toShort()
            val centerHz = androidEq.getCenterFreq(band) / 1000.0
            val gainDb = if (eq.bypassed) {
                0f
            } else {
                when {
                    centerHz < 320.0 -> eq.lowDb
                    centerHz > 3800.0 -> eq.highDb
                    else -> {
                        // Smooth transition blend across midrange bands
                        val distFromMid = abs(centerHz - 1200.0)
                        val midWeight = (1.0 - (distFromMid / 2800.0).coerceIn(0.0, 0.5)).toFloat()
                        val edgeDb = if (centerHz < 1200.0) eq.lowDb else eq.highDb
                        eq.midDb * midWeight + edgeDb * (1f - midWeight)
                    }
                }
            }
            val levelMb = (gainDb * 100f).toInt().coerceIn(minMb, maxMb).toShort()
            androidEq.setBandLevel(band, levelMb)
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    private fun releaseLocalPlayer() {
        runCatching { localEqualizer?.release() }
        localEqualizer = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        releaseGlobalEq()
        releaseLocalPlayer()
    }
}
