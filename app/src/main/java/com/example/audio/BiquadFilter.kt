package com.example.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Standard Robert Bristow-Johnson (Audio EQ Cookbook) 2nd-order Biquad Filter.
 * Used for real-time 3-band analog-modeled channel EQ (Low Shelf, Mid Peak, High Shelf)
 * as well as computing the exact frequency response magnitude curve for visualization.
 */
class BiquadFilter(
    val type: Type,
    val centerFreqHz: Double,
    val q: Double,
) {
    enum class Type {
        LOW_SHELF,
        PEAKING,
        HIGH_SHELF,
    }

    // Normalized coefficients (a0 divided out)
    @Volatile var b0 = 1.0; private set
    @Volatile var b1 = 0.0; private set
    @Volatile var b2 = 0.0; private set
    @Volatile var a1 = 0.0; private set
    @Volatile var a2 = 0.0; private set

    private var x1 = 0.0
    private var x2 = 0.0
    private var y1 = 0.0
    private var y2 = 0.0

    private var currentGainDb = Double.NaN
    private var currentSampleRate = 44100.0

    fun configure(gainDb: Double, sampleRate: Double) {
        if (gainDb == currentGainDb && sampleRate == currentSampleRate) return
        currentGainDb = gainDb
        currentSampleRate = sampleRate

        val coeffs = computeCoefficients(type, centerFreqHz, q, gainDb, sampleRate)
        b0 = coeffs.b0
        b1 = coeffs.b1
        b2 = coeffs.b2
        a1 = coeffs.a1
        a2 = coeffs.a2
    }

    fun process(input: Float): Float {
        val x0 = input.toDouble()
        val y0 = b0 * x0 + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2 = x1
        x1 = x0
        y2 = y1
        y1 = y0
        // Guard against denormals/NaN under extreme transitions
        if (y1.isNaN() || y1.isInfinite()) {
            reset()
            return 0f
        }
        return y0.toFloat()
    }

    fun reset() {
        x1 = 0.0
        x2 = 0.0
        y1 = 0.0
        y2 = 0.0
    }

    data class Coefficients(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    ) {
        fun magnitudeDbAt(freqHz: Double, sampleRate: Double): Double {
            val w = 2.0 * PI * freqHz / sampleRate
            val cosW = cos(w)
            val sinW = sin(w)
            val cos2W = cos(2.0 * w)
            val sin2W = sin(2.0 * w)

            val numRe = b0 + b1 * cosW + b2 * cos2W
            val numIm = -(b1 * sinW + b2 * sin2W)
            val denRe = 1.0 + a1 * cosW + a2 * cos2W
            val denIm = -(a1 * sinW + a2 * sin2W)

            val numMagSq = numRe * numRe + numIm * numIm
            val denMagSq = (denRe * denRe + denIm * denIm).coerceAtLeast(1e-18)
            val mag = sqrt(numMagSq / denMagSq).coerceAtLeast(1e-9)
            return 20.0 * log10(mag)
        }
    }

    companion object {
        const val LOW_FREQ_HZ = 100.0
        const val MID_FREQ_HZ = 1200.0
        const val HIGH_FREQ_HZ = 10000.0

        const val LOW_Q = 0.707
        const val MID_Q = 1.2
        const val HIGH_Q = 0.707

        fun computeCoefficients(
            type: Type,
            freqHz: Double,
            q: Double,
            gainDb: Double,
            sampleRate: Double,
        ): Coefficients {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * freqHz / sampleRate
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val alpha = sinW0 / (2.0 * q)
            val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha

            val b0: Double
            val b1: Double
            val b2: Double
            val a0: Double
            val a1: Double
            val a2: Double

            when (type) {
                Type.PEAKING -> {
                    b0 = 1.0 + alpha * a
                    b1 = -2.0 * cosW0
                    b2 = 1.0 - alpha * a
                    a0 = 1.0 + alpha / a
                    a1 = -2.0 * cosW0
                    a2 = 1.0 - alpha / a
                }
                Type.LOW_SHELF -> {
                    b0 = a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    b1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)
                    b2 = a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                    a1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW0)
                    a2 = (a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
                Type.HIGH_SHELF -> {
                    b0 = a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)
                    b1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)
                    b2 = a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)
                    a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                    a1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW0)
                    a2 = (a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha
                }
            }

            return Coefficients(
                b0 = b0 / a0,
                b1 = b1 / a0,
                b2 = b2 / a0,
                a1 = a1 / a0,
                a2 = a2 / a0,
            )
        }
    }
}

/**
 * 3-band analog-modeled channel equalizer (Low Shelf 100Hz, Mid Peak 1.2kHz, High Shelf 10kHz).
 */
class ThreeBandEqProcessor(private val sampleRate: Double = 44100.0) {
    private val lowFilter = BiquadFilter(BiquadFilter.Type.LOW_SHELF, BiquadFilter.LOW_FREQ_HZ, BiquadFilter.LOW_Q)
    private val midFilter = BiquadFilter(BiquadFilter.Type.PEAKING, BiquadFilter.MID_FREQ_HZ, BiquadFilter.MID_Q)
    private val highFilter = BiquadFilter(BiquadFilter.Type.HIGH_SHELF, BiquadFilter.HIGH_FREQ_HZ, BiquadFilter.HIGH_Q)

    fun update(eq: ChannelEqState) {
        lowFilter.configure(eq.lowDb.toDouble(), sampleRate)
        midFilter.configure(eq.midDb.toDouble(), sampleRate)
        highFilter.configure(eq.highDb.toDouble(), sampleRate)
    }

    fun process(input: Float, bypassed: Boolean): Float {
        if (bypassed) return input
        var s = lowFilter.process(input)
        s = midFilter.process(s)
        s = highFilter.process(s)
        return s
    }

    fun reset() {
        lowFilter.reset()
        midFilter.reset()
        highFilter.reset()
    }
}
