package com.infinum.sentinel.data.models.memory.triggers.shake

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import com.infinum.sentinel.data.models.memory.triggers.shared.SensorTrigger
import com.infinum.sentinel.data.models.memory.triggers.shared.samples.SampleQueue
import me.tatarka.inject.annotations.Inject

@Inject
internal class ShakeTrigger(
    context: Context,
    trigger: () -> Unit,
) : SensorTrigger(context, trigger, Sensor.TYPE_ACCELEROMETER, SampleQueue()) {
    companion object {
        /** The square of 11 m/s², a little over 1 g. Seismic's light preset; it was 13 m/s², the medium one. */
        internal const val MAGNITUDE_THRESHOLD = 121
    }

    override fun threshold(): Int = MAGNITUDE_THRESHOLD

    override fun processEvent(event: SensorEvent): Boolean {
        val ax = event.values[0]
        val ay = event.values[1]
        val az = event.values[2]
        val magnitudeSquared = ax * ax + ay * ay + (az * az).toDouble()
        return magnitudeSquared > threshold()
    }
}
