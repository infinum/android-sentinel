package com.infinum.sentinel.data.models.memory.triggers.shared

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.infinum.sentinel.data.models.memory.triggers.airplanemode.AirplaneModeOnTrigger
import com.infinum.sentinel.data.models.memory.triggers.shared.receiver.BroadcastReceiver
import com.infinum.sentinel.data.models.memory.triggers.usb.UsbConnectedTrigger
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
internal class BroadcastReceiverTriggerTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    // The triggers get no real broadcasts: the system's own USB state would reach the same receiver object as the ones
    // the tests hand it, and leave it flagged as an initial sticky broadcast.
    private val unregisteringContext =
        object : ContextWrapper(context) {
            override fun registerReceiver(
                receiver: android.content.BroadcastReceiver?,
                filter: IntentFilter?,
            ): Intent? = null

            override fun unregisterReceiver(receiver: android.content.BroadcastReceiver?) = Unit
        }

    private var triggered = 0

    private val usbConnected =
        Intent("android.hardware.usb.action.USB_STATE").putExtra("connected", true)

    private val airplaneModeOn =
        Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).putExtra("state", true)

    @Test
    fun enabledUsbTrigger_stillFiresAfterBackgroundAndForeground() {
        val trigger = onMainThread { UsbConnectedTrigger(unregisteringContext) { triggered++ } }
        trigger.active = true

        trigger.cycleThroughBackground()
        trigger.receive(usbConnected)
        trigger.stop()

        assertEquals(1, triggered)
    }

    @Test
    fun enabledAirplaneModeTrigger_stillFiresAfterBackgroundAndForeground() {
        val trigger = onMainThread { AirplaneModeOnTrigger(unregisteringContext) { triggered++ } }
        trigger.active = true

        trigger.cycleThroughBackground()
        trigger.receive(airplaneModeOn)
        trigger.stop()

        assertEquals(1, triggered)
    }

    @Test
    fun disabledTrigger_staysSilentAfterBackgroundAndForeground() {
        val trigger = onMainThread { UsbConnectedTrigger(unregisteringContext) { triggered++ } }
        trigger.active = false

        trigger.cycleThroughBackground()
        trigger.receive(usbConnected)
        trigger.stop()

        assertEquals(0, triggered)
    }

    @Test
    fun initialStickyBroadcast_isIgnoredAndLaterBroadcastIsDelivered() {
        val laterAction = "${context.packageName}.LATER"
        val laterDelivered = CountDownLatch(1)
        val deliveries = mutableListOf<String?>()
        val receiver =
            BroadcastReceiver {
                // The system keeps the battery state as a sticky broadcast.
                onAction(Intent.ACTION_BATTERY_CHANGED) { deliveries.add(it.action) }
                onAction(laterAction) {
                    deliveries.add(it.action)
                    laterDelivered.countDown()
                }
            }
        val sticky =
            ContextCompat.registerReceiver(context, receiver.receiver, receiver.filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        try {
            assertNotNull(sticky)
            // The sticky broadcast is queued on the main thread at registration, ahead of this one.
            context.sendBroadcast(Intent(laterAction).setPackage(context.packageName))

            assertTrue(laterDelivered.await(TIMEOUT_SECONDS, TimeUnit.SECONDS))
            assertEquals(listOf(laterAction), deliveries)
        } finally {
            context.unregisterReceiver(receiver.receiver)
        }
    }

    // The constructor posts a lifecycle observer to the main thread. Building there keeps it from running, and calling
    // start(), before construction has finished.
    private fun <T : BroadcastReceiverTrigger> onMainThread(create: () -> T): T {
        lateinit var trigger: T
        InstrumentationRegistry.getInstrumentation().runOnMainSync { trigger = create() }
        return trigger
    }

    // What ON_START, ON_STOP and the next ON_START do to the trigger.
    private fun BroadcastReceiverTrigger.cycleThroughBackground() {
        start()
        stop()
        start()
    }

    private fun BroadcastReceiverTrigger.receive(intent: Intent) =
        broadcastReceiver.receiver.onReceive(context, intent)

    private companion object {
        const val TIMEOUT_SECONDS = 5L
    }
}
