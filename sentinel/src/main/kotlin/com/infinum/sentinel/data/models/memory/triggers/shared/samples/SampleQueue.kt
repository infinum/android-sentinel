package com.infinum.sentinel.data.models.memory.triggers.shared.samples

import kotlin.time.Duration.Companion.milliseconds

/** Queue of samples. Keeps a running average.  */
internal class SampleQueue {
    companion object {
        /** Window size in ns. Used to compute the average.  */
        @Suppress("UnderscoresInNumericLiterals")
        private const val MAX_WINDOW_SIZE: Long = 500000000 // 0.5s
        private const val MIN_WINDOW_SIZE = MAX_WINDOW_SIZE shr 1 // 0.25s

        /**
         * Ensure the queue size never falls below this size, even if the device
         * fails to deliver this many events during the time window. The LG Ally
         * is one such device.
         */
        private const val MIN_QUEUE_SIZE = 4

        /**
         * Minimum time in ns between kept samples. The shake trigger asks for a reading every 0.2s,
         * but Android sends readings at the fastest rate any app on the device asked for, often every 10ms.
         * The 3/4 rule in [isTriggered] only works at the requested rate: with fast readings the quiet moments
         * between shake strokes outweigh the peaks, so a shake is never detected.
         * Readings that come sooner are dropped. This is a little under 0.2s to allow for jitter.
         */
        private val MIN_SAMPLE_SPACING_NANOS: Long = 180.milliseconds.inWholeNanoseconds
    }

    private val pool = SamplePool()
    private var oldest: Sample? = null
    private var newest: Sample? = null
    private var sampleCount = 0
    private var constrainedCount = 0

    /**
     * Adds a sample, unless it comes less than [MIN_SAMPLE_SPACING_NANOS] after the newest one.
     *
     * @param timestamp in nanoseconds of sample
     * @param triggered true if > threshold().
     */
    fun add(
        timestamp: Long,
        triggered: Boolean,
    ) {
        if (newest?.let { timestamp - it.timestamp < MIN_SAMPLE_SPACING_NANOS } == true) {
            return
        }

        // Purge samples that proceed window.
        purge(timestamp - MAX_WINDOW_SIZE)

        // Add the sample to the queue.
        val added =
            pool.acquire().apply {
                this.timestamp = timestamp
                this.triggered = triggered
                this.next = null
            }

        newest?.let {
            it.next = added
        }
        newest = added

        if (oldest == null) {
            oldest = added
        }

        // Update running average.
        sampleCount++
        if (triggered) {
            constrainedCount++
        }
    }

    /** Removes all samples from this queue.  */
    fun clear() {
        while (oldest != null) {
            val removed: Sample = oldest as Sample
            oldest = removed.next
            pool.release(removed)
        }
        newest = null
        sampleCount = 0
        constrainedCount = 0
    }

    /** Purges samples with timestamps older than cutoff.  */
    private fun purge(cutoff: Long) {
        while (
            sampleCount >= MIN_QUEUE_SIZE &&
            oldest != null &&
            (cutoff - (oldest?.timestamp ?: 0)) > 0
        ) { // Remove sample.
            val removed: Sample = oldest as Sample
            if (removed.triggered) {
                constrainedCount--
            }
            sampleCount--
            oldest = removed.next
            if (oldest == null) {
                newest = null
            }
            pool.release(removed)
        }
    }

    /**
     * Returns true if we have at least [MIN_QUEUE_SIZE] samples and at least 3/4 of those samples
     * are in requirement parameters.
     */
    val isTriggered: Boolean
        get() =
            if (newest != null && oldest != null) {
                hasWindowPassed(newest!!.timestamp, oldest!!.timestamp) && hasCountPassed()
            } else {
                false
            }

    private fun hasWindowPassed(
        newest: Long,
        oldest: Long,
    ) = newest - oldest >= MIN_WINDOW_SIZE

    /** 3/4 rounded up, so that one sample out of three, right after the trigger starts or clears, is not enough. */
    private fun hasCountPassed() = sampleCount >= MIN_QUEUE_SIZE && constrainedCount >= sampleCount - (sampleCount shr 2)
}
