package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Dedicated real-time 6-channel analog audio mixer engine running on a high-priority
 * audio thread with 44.1 kHz stereo PCM output.
 *
 * Signal chain per channel:
 * Source -> Gain Trim -> 3-Band Biquad EQ (Low 100Hz / Mid 1.2kHz / High 10kHz)
 *        -> Mute/Solo Gate -> Channel Fader -> Peak Meter Tap
 *        -> Equal-Power Stereo Pan -> Master Bus + AUX Reverb Send
 *
 * Master bus:
 * L/R Sum + Spring Reverb/Delay Return -> Analog Tape Saturation (tanh)
 *         -> Master Fader -> Stereo Peak/RMS VU Meters -> AudioTrack
 */
class AnalogMixerEngine {
    companion object {
        const val SAMPLE_RATE = 44100
        const val CHANNEL_COUNT = 6
        private const val BLOCK_FRAMES = 512
        private const val REVERB_BUFFER_LEN = 22050 // 500ms warm slap/spring tail
    }

    private data class EngineParams(
        val channels: List<ChannelState>,
        val master: MasterState,
        val micEnabled: Boolean,
    )

    private val paramsRef = AtomicReference(
        EngineParams(
            channels = defaultChannels(),
            master = MasterState(),
            micEnabled = false,
        )
    )

    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    private val _meterLevels = MutableStateFlow(MeterLevels())
    val meterLevels: StateFlow<MeterLevels> = _meterLevels.asStateFlow()

    // Per-channel independent 3-band biquad EQ chains
    private val eqProcessors = Array(CHANNEL_COUNT) { ThreeBandEqProcessor(SAMPLE_RATE.toDouble()) }
    private val synthSources = AudioSynthSources(SAMPLE_RATE.toDouble())

    // Simple stereo spring/plate reverb delay line
    private val reverbBufL = FloatArray(REVERB_BUFFER_LEN)
    private val reverbBufR = FloatArray(REVERB_BUFFER_LEN)
    private var reverbWriteIdx = 0
    private var reverbLpL = 0f
    private var reverbLpR = 0f

    fun updateState(channels: List<ChannelState>, master: MasterState, micPermissionGranted: Boolean) {
        paramsRef.set(EngineParams(channels, master, micPermissionGranted))
    }

    fun start() {
        if (running.getAndSet(true)) return
        audioThread = Thread({ runAudioLoop() }, "NadaDeskAudioEngine").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running.set(false)
        audioThread?.join(600)
        audioThread = null
        _meterLevels.value = MeterLevels()
    }

    fun release() {
        stop()
    }

    @SuppressLint("MissingPermission")
    private fun runAudioLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)

        val minBufBytes = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(BLOCK_FRAMES * 4)

        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBufBytes * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running.set(false)
            return
        }

        // Optional AudioRecord for Channel 6 (Live Microphone)
        var audioRecord: AudioRecord? = null
        val micPcm = ShortArray(BLOCK_FRAMES)

        val outPcm = ShortArray(BLOCK_FRAMES * 2)
        val synthFrame = FloatArray(5)
        val chPeaks = FloatArray(CHANNEL_COUNT)
        val smoothedChPeaks = FloatArray(CHANNEL_COUNT)

        var smoothedMasterPeakL = 0f
        var smoothedMasterPeakR = 0f
        var smoothedRmsL = 0f
        var smoothedRmsR = 0f
        var clipHoldL = 0
        var clipHoldR = 0

        var meterEmitCounter = 0

        synthSources.reset()
        eqProcessors.forEach { it.reset() }
        reverbBufL.fill(0f)
        reverbBufR.fill(0f)

        try {
            audioTrack.play()
        } catch (_: Throwable) {
            audioTrack.release()
            running.set(false)
            return
        }

        try {
            while (running.get()) {
                val params = paramsRef.get()
                val channels = params.channels
                val master = params.master

                // Manage AudioRecord lifecycle based on CH6 mute & permission
                val micChannel = channels.getOrNull(5)
                val anySolo = channels.any { it.solo }
                val micActive = params.micEnabled && micChannel != null &&
                    !micChannel.muted && (!anySolo || micChannel.solo)

                if (micActive && audioRecord == null) {
                    audioRecord = tryOpenMicRecorder()
                } else if (!micActive && audioRecord != null) {
                    safeReleaseMic(audioRecord)
                    audioRecord = null
                }

                val micSamplesRead = if (audioRecord != null) {
                    try {
                        audioRecord.read(micPcm, 0, BLOCK_FRAMES, AudioRecord.READ_NON_BLOCKING)
                    } catch (_: Throwable) {
                        0
                    }
                } else {
                    0
                }

                // Update biquad EQ filters smoothly once per block
                for (i in 0 until CHANNEL_COUNT) {
                    eqProcessors[i].update(channels[i].eq)
                }

                val masterGain = dbToLinearGain(master.faderDb)
                val satDrive = if (master.saturationEnabled) 1f + master.saturationDrive * 2.4f else 1f
                val satNorm = if (master.saturationEnabled) 1f / tanh(satDrive) else 1f
                val revReturn = master.reverbReturn * 0.45f

                // Precompute per-channel gains & equal-power pan
                val chGains = FloatArray(CHANNEL_COUNT)
                val chPanL = FloatArray(CHANNEL_COUNT)
                val chPanR = FloatArray(CHANNEL_COUNT)
                val chAux = FloatArray(CHANNEL_COUNT)
                val chBypass = BooleanArray(CHANNEL_COUNT)

                for (i in 0 until CHANNEL_COUNT) {
                    val ch = channels[i]
                    val audible = !ch.muted && (!anySolo || ch.solo)
                    val trim = dbToLinearGain(ch.gainDb)
                    val faderGain = dbToLinearGain(ch.faderDb)
                    chGains[i] = if (audible) trim * faderGain else 0f
                    val angle = ((ch.pan + 1f) * 0.5f) * (PI / 2.0)
                    chPanL[i] = cos(angle).toFloat()
                    chPanR[i] = sin(angle).toFloat()
                    chAux[i] = ch.auxSend
                    chBypass[i] = ch.eq.bypassed
                    chPeaks[i] = 0f
                }

                var blockPeakL = 0f
                var blockPeakR = 0f
                var blockSqSumL = 0.0
                var blockSqSumR = 0.0

                for (frame in 0 until BLOCK_FRAMES) {
                    synthSources.nextFrame(master.bpm, master.toneType, synthFrame)

                    var sumL = 0f
                    var sumR = 0f
                    var auxBus = 0f

                    for (chIdx in 0 until CHANNEL_COUNT) {
                        val rawSample = if (chIdx < 5) {
                            synthFrame[chIdx]
                        } else {
                            if (frame < micSamplesRead) {
                                micPcm[frame] / 32768f
                            } else {
                                0f
                            }
                        }

                        // Preamp gain trim before EQ (like a real analog channel strip)
                        val preGain = dbToLinearGain(channels[chIdx].gainDb)
                        val eqIn = rawSample * preGain
                        val eqOut = eqProcessors[chIdx].process(eqIn, chBypass[chIdx])

                        // Apply Mute/Solo + Fader
                        val ch = channels[chIdx]
                        val audible = !ch.muted && (!anySolo || ch.solo)
                        val faderGain = if (audible) dbToLinearGain(ch.faderDb) else 0f
                        val postFader = eqOut * faderGain

                        val p = abs(postFader)
                        if (p > chPeaks[chIdx]) chPeaks[chIdx] = p

                        sumL += postFader * chPanL[chIdx]
                        sumR += postFader * chPanR[chIdx]
                        auxBus += postFader * chAux[chIdx]
                    }

                    // Dual-tap stereo spring/plate reverb return
                    val readIdx1 = (reverbWriteIdx + REVERB_BUFFER_LEN - 9930) % REVERB_BUFFER_LEN
                    val readIdx2 = (reverbWriteIdx + REVERB_BUFFER_LEN - 14820) % REVERB_BUFFER_LEN
                    val revReadL = reverbBufL[readIdx1] * 0.65f + reverbBufR[readIdx2] * 0.35f
                    val revReadR = reverbBufR[readIdx1] * 0.65f + reverbBufL[readIdx2] * 0.35f

                    reverbLpL += 0.22f * (revReadL - reverbLpL)
                    reverbLpR += 0.22f * (revReadR - reverbLpR)

                    reverbBufL[reverbWriteIdx] = (auxBus * 0.65f + reverbLpR * 0.48f).coerceIn(-2f, 2f)
                    reverbBufR[reverbWriteIdx] = (auxBus * 0.58f + reverbLpL * 0.48f).coerceIn(-2f, 2f)
                    reverbWriteIdx = (reverbWriteIdx + 1) % REVERB_BUFFER_LEN

                    var busL = (sumL * 0.55f) + reverbLpL * revReturn
                    var busR = (sumR * 0.55f) + reverbLpR * revReturn

                    // Analog tape soft saturation
                    if (master.saturationEnabled) {
                        busL = tanh(busL * satDrive) * satNorm
                        busR = tanh(busR * satDrive) * satNorm
                    }

                    busL *= masterGain
                    busR *= masterGain

                    val absL = abs(busL)
                    val absR = abs(busR)
                    if (absL > blockPeakL) blockPeakL = absL
                    if (absR > blockPeakR) blockPeakR = absR
                    blockSqSumL += (busL * busL).toDouble()
                    blockSqSumR += (busR * busR).toDouble()

                    // Soft ceiling safety clip for PCM16
                    val outL = (busL.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    val outR = (busR.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    val idx = frame * 2
                    outPcm[idx] = outL
                    outPcm[idx + 1] = outR
                }

                audioTrack.write(outPcm, 0, outPcm.size)

                // Ballistic smoothing for LED ladders & Analog VU meters
                val blockRmsL = sqrt(blockSqSumL / BLOCK_FRAMES).toFloat()
                val blockRmsR = sqrt(blockSqSumR / BLOCK_FRAMES).toFloat()

                for (i in 0 until CHANNEL_COUNT) {
                    val target = chPeaks[i].coerceIn(0f, 1.4f)
                    smoothedChPeaks[i] = if (target > smoothedChPeaks[i]) {
                        target
                    } else {
                        smoothedChPeaks[i] * 0.84f
                    }
                }

                smoothedMasterPeakL = if (blockPeakL > smoothedMasterPeakL) blockPeakL else smoothedMasterPeakL * 0.86f
                smoothedMasterPeakR = if (blockPeakR > smoothedMasterPeakR) blockPeakR else smoothedMasterPeakR * 0.86f
                // Classic VU meter damping (~300ms integration)
                smoothedRmsL += (blockRmsL - smoothedRmsL) * 0.22f
                smoothedRmsR += (blockRmsR - smoothedRmsR) * 0.22f

                if (blockPeakL >= 0.99f) clipHoldL = 22 else if (clipHoldL > 0) clipHoldL--
                if (blockPeakR >= 0.99f) clipHoldR = 22 else if (clipHoldR > 0) clipHoldR--

                meterEmitCounter++
                if (meterEmitCounter >= 2) {
                    meterEmitCounter = 0
                    _meterLevels.value = MeterLevels(
                        channelPeaks = smoothedChPeaks.copyOf(),
                        masterLeftPeak = smoothedMasterPeakL.coerceIn(0f, 1.2f),
                        masterRightPeak = smoothedMasterPeakR.coerceIn(0f, 1.2f),
                        masterLeftRms = smoothedRmsL.coerceIn(0f, 1.2f),
                        masterRightRms = smoothedRmsR.coerceIn(0f, 1.2f),
                        clippingLeft = clipHoldL > 0,
                        clippingRight = clipHoldR > 0,
                    )
                }
            }
        } finally {
            safeReleaseMic(audioRecord)
            try {
                audioTrack.pause()
                audioTrack.flush()
            } catch (_: Throwable) {}
            audioTrack.release()
        }
    }

    @SuppressLint("MissingPermission")
    private fun tryOpenMicRecorder(): AudioRecord? {
        return try {
            val minBuf = AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(BLOCK_FRAMES * 2)
            val rec = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
            if (rec.state == AudioRecord.STATE_INITIALIZED) {
                rec.startRecording()
                rec
            } else {
                rec.release()
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun safeReleaseMic(rec: AudioRecord?) {
        if (rec == null) return
        try {
            rec.stop()
        } catch (_: Throwable) {}
        try {
            rec.release()
        } catch (_: Throwable) {}
    }
}
