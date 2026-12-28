package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Zero-allocation real-time procedural audio generators so every mixer channel
 * has a rich musical or diagnostic signal for auditioning the 3-band EQ immediately.
 */
class AudioSynthSources(private val sampleRate: Double) {
    private val rng = Random(42)

    // Sequencer timing
    private var sampleCounter = 0L
    private var lastStep = -1
    private var stepSamplePos = 0

    // Drum synthesis state
    private var kickEnv = 0f
    private var kickPhase = 0.0
    private var snareEnv = 0f
    private var snarePhase = 0.0
    private var hatEnv = 0f

    // Bass synthesis state
    private var bassPhase = 0.0
    private var bassSubPhase = 0.0
    private var bassEnv = 0f
    private var bassFreq = 55.0
    private var bassLpState = 0f

    // Keys (warm poly chord pad) state
    private val keyPhases = DoubleArray(4)
    private var keyEnv = 0f
    private val keyNotes = doubleArrayOf(220.0, 261.63, 329.63, 392.0)

    // Lead arp synthesis state
    private var leadPhase = 0.0
    private var leadEnv = 0f
    private var leadFreq = 440.0
    private var leadLpState = 0f

    // Test tone generator state (CH 5)
    private var tonePhase = 0.0
    private var sweepPhase = 0.0
    private var sweepPos = 0.0
    private var pinkB0 = 0f
    private var pinkB1 = 0f
    private var pinkB2 = 0f
    private var pinkB3 = 0f
    private var pinkB4 = 0f
    private var pinkB5 = 0f
    private var pinkB6 = 0f

    // Pre-allocated step notes (16-step bar in A minor)
    private val kickSteps = intArrayOf(1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 1, 0)
    private val snareSteps = intArrayOf(0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0)
    private val hatSteps = intArrayOf(1, 0, 1, 1, 1, 0, 1, 0, 1, 0, 1, 1, 1, 0, 1, 1)

    // MIDI note numbers for bassline & lead arp
    private val bassMidi = intArrayOf(33, 0, 33, 0, 36, 0, 33, 0, 29, 0, 29, 0, 31, 0, 33, 35)
    private val leadMidi = intArrayOf(69, 72, 76, 72, 79, 76, 72, 69, 65, 69, 72, 76, 74, 71, 67, 71)
    private val chordProg = arrayOf(
        doubleArrayOf(220.0, 261.63, 329.63, 392.0),  // Am7
        doubleArrayOf(261.63, 329.63, 392.0, 493.88), // Cmaj7
        doubleArrayOf(174.61, 220.0, 261.63, 329.63), // Fmaj7
        doubleArrayOf(196.0, 246.94, 293.66, 392.0),  // G6
    )

    private fun midiToHz(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun reset() {
        sampleCounter = 0L
        lastStep = -1
        stepSamplePos = 0
        kickEnv = 0f; snareEnv = 0f; hatEnv = 0f
        bassEnv = 0f; keyEnv = 0f; leadEnv = 0f
    }

    /**
     * Generates one frame of 5 synth sources (drum, bass, keys, lead, tone) into [outSamples].
     */
    fun nextFrame(bpm: Int, toneType: ToneWaveType, outSamples: FloatArray) {
        val safeBpm = bpm.coerceIn(60, 180)
        val samplesPerStep = (sampleRate * 60.0 / (safeBpm * 4.0)).toInt().coerceAtLeast(100)
        val currentStep = ((sampleCounter / samplesPerStep) % 16L).toInt()
        val barIdx = ((sampleCounter / (samplesPerStep * 16L)) % 4L).toInt()

        if (currentStep != lastStep) {
            lastStep = currentStep
            stepSamplePos = 0
            if (kickSteps[currentStep] == 1) {
                kickEnv = 1f
                kickPhase = 0.0
            }
            if (snareSteps[currentStep] == 1) {
                snareEnv = 1f
                snarePhase = 0.0
            }
            if (hatSteps[currentStep] == 1) {
                hatEnv = if (currentStep % 2 == 0) 0.65f else 0.35f
            }
            val bNote = bassMidi[currentStep]
            if (bNote > 0) {
                bassFreq = midiToHz(bNote)
                bassEnv = 1f
            }
            if (currentStep == 0 || currentStep == 8) {
                val chord = chordProg[barIdx]
                for (i in 0..3) keyNotes[i] = chord[i]
                keyEnv = 0.85f
            }
            leadFreq = midiToHz(leadMidi[currentStep])
            leadEnv = if (currentStep % 2 == 0) 0.9f else 0.6f
        }

        // --- CH 1: DRUM ---
        var drum = 0f
        if (kickEnv > 0.0005f) {
            val kFreq = 46.0 + 115.0 * kickEnv * kickEnv
            kickPhase += 2.0 * PI * kFreq / sampleRate
            drum += (sin(kickPhase).toFloat() * kickEnv * 0.72f)
            kickEnv *= 0.99915f
        }
        if (snareEnv > 0.0005f) {
            snarePhase += 2.0 * PI * 190.0 / sampleRate
            val noise = (rng.nextFloat() * 2f - 1f)
            val body = sin(snarePhase).toFloat() * 0.4f
            drum += (body + noise * 0.65f) * snareEnv * 0.46f
            snareEnv *= 0.9985f
        }
        if (hatEnv > 0.0005f) {
            val white = (rng.nextFloat() * 2f - 1f)
            drum += white * hatEnv * 0.22f
            hatEnv *= 0.9962f
        }
        outSamples[0] = tanh(drum * 1.15f) * 0.82f

        // --- CH 2: BASS ---
        var bass = 0f
        if (bassEnv > 0.0005f) {
            bassPhase += bassFreq / sampleRate
            if (bassPhase >= 1.0) bassPhase -= 1.0
            bassSubPhase += (bassFreq * 0.5) / sampleRate
            if (bassSubPhase >= 1.0) bassSubPhase -= 1.0
            val saw = (bassPhase * 2.0 - 1.0).toFloat()
            val sub = sin(bassSubPhase * 2.0 * PI).toFloat()
            val raw = saw * 0.65f + sub * 0.5f
            val cutoff = 0.08f + 0.22f * bassEnv
            bassLpState += cutoff * (raw - bassLpState)
            bass = bassLpState * bassEnv * 0.62f
            bassEnv *= 0.99945f
        }
        outSamples[1] = bass

        // --- CH 3: KEYS ---
        var keys = 0f
        if (keyEnv > 0.0005f) {
            val vib = 1.0 + 0.002 * sin(2.0 * PI * 4.5 * sampleCounter / sampleRate)
            var sum = 0f
            for (i in 0..3) {
                keyPhases[i] += 2.0 * PI * keyNotes[i] * vib / sampleRate
                if (keyPhases[i] >= 2.0 * PI) keyPhases[i] -= 2.0 * PI
                // Electric piano tone: fundamental + bell harmonic
                val ph = keyPhases[i]
                sum += (sin(ph) + 0.28 * sin(2.0 * ph) * keyEnv).toFloat()
            }
            keys = sum * 0.16f * keyEnv
            keyEnv *= 0.99982f
        }
        outSamples[2] = keys

        // --- CH 4: LEAD ---
        var lead = 0f
        if (leadEnv > 0.0005f) {
            leadPhase += leadFreq / sampleRate
            if (leadPhase >= 1.0) leadPhase -= 1.0
            val pulse = if (leadPhase < 0.35) 0.7f else -0.7f
            val brightSaw = (leadPhase * 2.0 - 1.0).toFloat()
            val raw = pulse * 0.5f + brightSaw * 0.5f
            val cutoff = 0.18f + 0.55f * leadEnv
            leadLpState += cutoff * (raw - leadLpState)
            lead = leadLpState * leadEnv * 0.34f
            leadEnv *= 0.99925f
        }
        outSamples[3] = lead

        // --- CH 5: TEST GENERATOR ---
        val white = rng.nextFloat() * 2f - 1f
        val tone = when (toneType) {
            ToneWaveType.WHITE_NOISE -> white * 0.38f
            ToneWaveType.PINK_NOISE -> {
                pinkB0 = 0.99886f * pinkB0 + white * 0.0555179f
                pinkB1 = 0.99332f * pinkB1 + white * 0.0750759f
                pinkB2 = 0.96900f * pinkB2 + white * 0.1538520f
                pinkB3 = 0.86650f * pinkB3 + white * 0.3104856f
                pinkB4 = 0.55000f * pinkB4 + white * 0.5329522f
                pinkB5 = -0.7616f * pinkB5 - white * 0.0168980f
                val pink = pinkB0 + pinkB1 + pinkB2 + pinkB3 + pinkB4 + pinkB5 + pinkB6 + white * 0.5362f
                pinkB6 = white * 0.115926f
                pink * 0.09f
            }
            ToneWaveType.SINE_440 -> {
                tonePhase += 2.0 * PI * 440.0 / sampleRate
                if (tonePhase >= 2.0 * PI) tonePhase -= 2.0 * PI
                sin(tonePhase).toFloat() * 0.42f
            }
            ToneWaveType.SWEEP -> {
                sweepPos += 1.0 / (sampleRate * 4.0)
                if (sweepPos >= 1.0) sweepPos -= 1.0
                val freq = 45.0 * exp(sweepPos * 5.7) // ~45Hz -> ~13.4kHz log sweep
                sweepPhase += 2.0 * PI * freq / sampleRate
                if (sweepPhase >= 2.0 * PI) sweepPhase -= 2.0 * PI
                sin(sweepPhase).toFloat() * 0.40f
            }
        }
        outSamples[4] = tone

        sampleCounter++
        stepSamplePos++
    }
}
