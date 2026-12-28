package com.example.audio

import kotlin.math.pow

enum class ChannelSourceType(val shortLabel: String, val displayLabel: String) {
    DRUM("DRM", "Drum Analog"),
    BASS("BAS", "Bass Sub"),
    KEYS("KEY", "Keys Rhodes"),
    LEAD("LED", "Lead Arp"),
    TONE("TON", "Generator Nada"),
    MIC("MIC", "Mikrofon Langsung"),
}

enum class ToneWaveType(val label: String) {
    PINK_NOISE("Pink Noise"),
    WHITE_NOISE("White Noise"),
    SINE_440("Sinus 440Hz"),
    SWEEP("Sapuan Frek."),
}

data class ChannelEqState(
    val highDb: Float = 0f, // 10 kHz Shelf, -15..+15 dB
    val midDb: Float = 0f,  // 1.2 kHz Bell, -15..+15 dB
    val lowDb: Float = 0f,  // 100 Hz Shelf, -15..+15 dB
    val bypassed: Boolean = false,
) {
    companion object {
        const val MIN_DB = -15f
        const val MAX_DB = 15f
    }

    fun isFlat(): Boolean = highDb == 0f && midDb == 0f && lowDb == 0f
}

data class EqPreset(
    val id: String,
    val name: String,
    val highDb: Float,
    val midDb: Float,
    val lowDb: Float,
) {
    companion object {
        val BUILT_IN = listOf(
            EqPreset("flat", "Flat", 0f, 0f, 0f),
            EqPreset("vocal", "Vokal", 3.5f, 4.0f, -3.0f),
            EqPreset("bass_boost", "Bass Dalam", 0.5f, -2.0f, 8.5f),
            EqPreset("bright", "Cerah", 7.5f, 1.5f, -1.0f),
            EqPreset("warm", "Hangat", -3.0f, 1.5f, 5.0f),
            EqPreset("punch", "Kick Punch", 2.5f, -3.5f, 6.5f),
            EqPreset("radio", "Radio", -6.0f, 7.0f, -9.0f),
            EqPreset("acoustic", "Akustik", 4.5f, -1.5f, 2.5f),
        )
    }
}

data class ChannelState(
    val id: Int,
    val number: Int,
    val name: String,
    val source: ChannelSourceType,
    val gainDb: Float = 0f,     // -12..+12 dB preamp trim
    val eq: ChannelEqState = ChannelEqState(),
    val pan: Float = 0f,        // -1.0 (L) .. +1.0 (R)
    val auxSend: Float = 0.15f, // 0.0 .. 1.0 reverb send
    val fader: Float = 0.78f,   // 0.0 .. 1.0 (~0.78 = unity 0 dB)
    val muted: Boolean = false,
    val solo: Boolean = false,
) {
    val faderDb: Float get() = faderPositionToDb(fader)

    companion object {
        const val UNITY_FADER = 0.78f
        const val MIN_GAIN_DB = -12f
        const val MAX_GAIN_DB = 12f
    }
}

data class MasterState(
    val fader: Float = 0.78f,
    val saturationEnabled: Boolean = true,
    val saturationDrive: Float = 0.3f, // 0.0..1.0
    val reverbReturn: Float = 0.4f,    // 0.0..1.0
    val bpm: Int = 112,
    val toneType: ToneWaveType = ToneWaveType.PINK_NOISE,
) {
    val faderDb: Float get() = faderPositionToDb(fader)
}

data class SavedScene(
    val id: String,
    val name: String,
    val channels: List<ChannelState>,
    val master: MasterState,
)

enum class ConsoleTab(val label: String) {
    MIXER("Mixer"),
    EQ_FOCUS("EQ Fokus"),
    MEDIA("Musik"),
    MASTER("Master"),
}

data class ExternalMediaState(
    val externalAudioActive: Boolean = false,
    val mediaVolume: Float = 0.7f,
    val globalEqEnabled: Boolean = false,
    val globalEqSupported: Boolean = true,
    val globalEqStatus: String? = null,
    val globalEq: ChannelEqState = ChannelEqState(),
    val localTrackUri: String? = null,
    val localTrackName: String? = null,
    val localTrackPlaying: Boolean = false,
    val localPositionMs: Int = 0,
    val localDurationMs: Int = 0,
    val localEqSupported: Boolean = true,
    val localEq: ChannelEqState = ChannelEqState(),
    val lastActionMessage: String? = null,
)

data class MeterLevels(
    val channelPeaks: FloatArray = FloatArray(6),
    val masterLeftPeak: Float = 0f,
    val masterRightPeak: Float = 0f,
    val masterLeftRms: Float = 0f,
    val masterRightRms: Float = 0f,
    val clippingLeft: Boolean = false,
    val clippingRight: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MeterLevels) return false
        return channelPeaks.contentEquals(other.channelPeaks) &&
            masterLeftPeak == other.masterLeftPeak &&
            masterRightPeak == other.masterRightPeak &&
            masterLeftRms == other.masterLeftRms &&
            masterRightRms == other.masterRightRms &&
            clippingLeft == other.clippingLeft &&
            clippingRight == other.clippingRight
    }

    override fun hashCode(): Int {
        var result = channelPeaks.contentHashCode()
        result = 31 * result + masterLeftPeak.hashCode()
        result = 31 * result + masterRightPeak.hashCode()
        result = 31 * result + masterLeftRms.hashCode()
        result = 31 * result + masterRightRms.hashCode()
        result = 31 * result + clippingLeft.hashCode()
        result = 31 * result + clippingRight.hashCode()
        return result
    }
}

data class MixerUiState(
    val channels: List<ChannelState> = defaultChannels(),
    val master: MasterState = MasterState(),
    val isPlaying: Boolean = false,
    val selectedChannelId: Int = 0,
    val activeTab: ConsoleTab = ConsoleTab.MIXER,
    val micPermissionGranted: Boolean = false,
    val micStatusMessage: String? = null,
    val savedScenes: List<SavedScene> = emptyList(),
    val externalMedia: ExternalMediaState = ExternalMediaState(),
)

fun defaultChannels(): List<ChannelState> = listOf(
    ChannelState(
        id = 0, number = 1, name = "DRUM", source = ChannelSourceType.DRUM,
        gainDb = 1.5f, eq = ChannelEqState(highDb = 2.0f, midDb = -1.5f, lowDb = 3.0f),
        pan = 0f, auxSend = 0.12f, fader = 0.80f,
    ),
    ChannelState(
        id = 1, number = 2, name = "BASS", source = ChannelSourceType.BASS,
        gainDb = 0f, eq = ChannelEqState(highDb = -2.0f, midDb = 1.0f, lowDb = 4.0f),
        pan = 0f, auxSend = 0.05f, fader = 0.78f,
    ),
    ChannelState(
        id = 2, number = 3, name = "KEYS", source = ChannelSourceType.KEYS,
        gainDb = 0f, eq = ChannelEqState(highDb = 1.5f, midDb = 2.5f, lowDb = -1.5f),
        pan = -0.25f, auxSend = 0.35f, fader = 0.72f,
    ),
    ChannelState(
        id = 3, number = 4, name = "LEAD", source = ChannelSourceType.LEAD,
        gainDb = -1.0f, eq = ChannelEqState(highDb = 4.0f, midDb = 1.5f, lowDb = -3.0f),
        pan = 0.28f, auxSend = 0.42f, fader = 0.66f,
    ),
    ChannelState(
        id = 4, number = 5, name = "TONE", source = ChannelSourceType.TONE,
        gainDb = 0f, eq = ChannelEqState(highDb = 0f, midDb = 0f, lowDb = 0f),
        pan = 0f, auxSend = 0.0f, fader = 0.55f, muted = true,
    ),
    ChannelState(
        id = 5, number = 6, name = "MIC", source = ChannelSourceType.MIC,
        gainDb = 3.0f, eq = ChannelEqState(highDb = 2.0f, midDb = 3.0f, lowDb = -2.5f),
        pan = 0f, auxSend = 0.28f, fader = 0.75f, muted = true,
    ),
)

/**
 * Analog console logarithmic fader law:
 * 0.0 -> -inf (gain 0)
 * 0.78 -> 0 dB (unity gain 1.0)
 * 1.0 -> +6 dB (gain ~2.0)
 */
fun faderPositionToDb(pos: Float): Float {
    val p = pos.coerceIn(0f, 1f)
    if (p <= 0.005f) return Float.NEGATIVE_INFINITY
    return if (p >= ChannelState.UNITY_FADER) {
        val norm = (p - ChannelState.UNITY_FADER) / (1f - ChannelState.UNITY_FADER)
        norm * 6f
    } else {
        val norm = p / ChannelState.UNITY_FADER
        // Smooth audio taper curve down to -60 dB
        -60f * (1f - norm.pow(0.45f))
    }
}

fun dbToLinearGain(db: Float): Float {
    if (db.isInfinite() && db < 0f) return 0f
    return 10.0.pow(db.toDouble() / 20.0).toFloat()
}

fun formatDb(db: Float, showPlus: Boolean = true): String {
    if (db.isInfinite() && db < 0f || db <= -58f) return "-∞"
    val rounded = if (kotlin.math.abs(db) < 0.05f) 0f else db
    return if (showPlus && rounded > 0f) {
        String.format("+%.1f", rounded)
    } else {
        String.format("%.1f", rounded)
    }
}

fun formatPan(pan: Float): String {
    val pct = (pan * 100f).toInt()
    return when {
        kotlin.math.abs(pct) < 3 -> "C"
        pct < 0 -> "L${-pct}"
        else -> "R$pct"
    }
}
