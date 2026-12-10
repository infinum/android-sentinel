package com.infinum.sentinel.data.models.memory.triggers.shared.samples

import com.infinum.sentinel.data.models.memory.triggers.shake.ShakeTrigger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.withSign
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The shake trigger asks for a reading every 200 ms, but Android sends readings at the fastest rate any app on the
 * device asked for. These tests feed the same shake at the rates seen on phones and expect it to be detected at each.
 */
internal class SampleQueueTest {
    private companion object {
        const val GRAVITY = 9.81
        const val NANOS_IN_MILLI = 1_000_000L
        const val SHAKE_FREQUENCY = 4.0 // strokes per second
        const val SHAKE_PEAK = 40.0 // m/s², about 4 g
        const val SHAKE_SHARPNESS = 3.0 // peaks at the end of each stroke, quiet in between, like a hand shake
        const val TEMPO_DRIFT = 0.15
        const val TEMPO_DRIFT_RATE = 1.3 // rad/s
        const val SECONDS = 3
        const val REQUESTED_RATE_MS = 200L
    }

    @Test
    fun `detects a hard shake when readings arrive every 200 ms`() {
        assertTrue(detections(readingEveryMs = 200, ::shake) > 0)
    }

    @Test
    fun `detects a hard shake when readings arrive every 66 ms`() {
        assertTrue(detections(readingEveryMs = 66, ::shake) > 0)
    }

    @Test
    fun `detects a hard shake when readings arrive every 20 ms`() {
        assertTrue(detections(readingEveryMs = 20, ::shake) > 0)
    }

    @Test
    fun `detects a hard shake when readings arrive every 10 ms`() {
        assertTrue(detections(readingEveryMs = 10, ::shake) > 0)
    }

    @Test
    fun `ignores a phone lying still`() {
        listOf(10, 20, 66, 200).forEach {
            assertEquals(0, detections(readingEveryMs = it) { 0.0 })
        }
    }

    @Test
    fun `ignores a single bump`() {
        listOf(10, 20, 66, 200).forEach {
            assertEquals(0, detections(readingEveryMs = it) { seconds -> if (seconds in 1.0..1.1) SHAKE_PEAK else 0.0 })
        }
    }

    @Test
    fun `ignores a bump right after it starts listening`() {
        listOf(10, 20, 66, 200).forEach { rate ->
            (0..400 step 10).forEach { startMs ->
                val bump = startMs / 1000.0..(startMs + 100) / 1000.0
                val detected = detections(readingEveryMs = rate) { seconds -> if (seconds in bump) SHAKE_PEAK else 0.0 }
                assertEquals("every $rate ms, bump at $startMs ms", 0, detected)
            }
        }
    }

    @Test
    fun `ignores a bump right after a shake clears the queue`() {
        val queue = SampleQueue()
        assertTrue(queue.feed(true, true, true, true).last())
        queue.clear()
        assertEquals(List(6) { false }, queue.feed(true, false, false, false, false, false, startMs = 1000))
    }

    @Test
    fun `needs four samples before it reports a shake`() {
        assertEquals(listOf(false, false, false, true), SampleQueue().feed(true, true, true, true))
    }

    @Test
    fun `needs three of four samples over the threshold`() {
        assertEquals(List(4) { false }, SampleQueue().feed(true, false, true, false))
        assertTrue(SampleQueue().feed(false, true, true, true).last())
        assertTrue(SampleQueue().feed(true, true, false, true).last())
    }

    /** Sideways acceleration in m/s² at [seconds] into a hand shake, whose tempo drifts by up to 15%. */
    private fun shake(seconds: Double): Double {
        val strokes = SHAKE_FREQUENCY * (seconds - TEMPO_DRIFT / TEMPO_DRIFT_RATE * (cos(TEMPO_DRIFT_RATE * seconds) - 1))
        val stroke = sin(2 * PI * strokes)
        return (abs(stroke).pow(SHAKE_SHARPNESS) * SHAKE_PEAK).withSign(stroke)
    }

    /** Adds a reading every 200 ms, the rate the shake trigger asks for, and returns [SampleQueue.isTriggered] after each. */
    private fun SampleQueue.feed(
        vararg readings: Boolean,
        startMs: Long = 0,
    ): List<Boolean> =
        readings.mapIndexed { index, triggered ->
            add((startMs + index * REQUESTED_RATE_MS) * NANOS_IN_MILLI, triggered)
            isTriggered
        }

    /** Feeds [SECONDS] of readings to a queue the way the shake trigger does and counts the shakes it reports. */
    private fun detections(
        readingEveryMs: Int,
        sideways: (Double) -> Double,
    ): Int {
        val queue = SampleQueue()
        var count = 0
        var timestamp = 0L
        while (timestamp < SECONDS * 1000 * NANOS_IN_MILLI) {
            val x = sideways(timestamp.toDouble() / (1000 * NANOS_IN_MILLI))
            queue.add(timestamp, x * x + GRAVITY * GRAVITY > ShakeTrigger.MAGNITUDE_THRESHOLD)
            if (queue.isTriggered) {
                queue.clear()
                count++
            }
            timestamp += readingEveryMs * NANOS_IN_MILLI
        }
        return count
    }
}
