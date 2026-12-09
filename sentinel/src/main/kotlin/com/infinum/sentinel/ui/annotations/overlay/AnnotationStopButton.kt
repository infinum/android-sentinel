package com.infinum.sentinel.ui.annotations.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.view.ContextThemeWrapper
import android.view.MotionEvent
import android.view.View
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.infinum.sentinel.R

/**
 * The draggable control that ends capture.
 *
 * A tap ends capture. A long press reopens the Sentinel panel with capture still armed.
 *
 * Implements [SentinelOverlayView] so target resolution skips it and taps resolve to the app
 * underneath.
 */
@SuppressLint("ViewConstructor")
internal class AnnotationStopButton(
    context: Context,
) : FloatingActionButton(ContextThemeWrapper(context, R.style.Sentinel_Theme)),
    SentinelOverlayView {
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    var onStop: (() -> Unit)? = null
    var onReopen: (() -> Unit)? = null

    init {
        setImageResource(R.drawable.sentinel_ic_close)
        contentDescription = context.getString(R.string.sentinel_annotations_stop)
        setOnClickListener { onStop?.invoke() }
        setOnLongClickListener {
            onReopen?.invoke()
            true
        }
    }

    /** Drags follow the finger; a tap still reaches the click listener. */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        var consumed = false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX - translationX
                downY = event.rawY - translationY
                dragging = false
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging &&
                    (kotlin.math.abs(dx - translationX) > touchSlop || kotlin.math.abs(dy - translationY) > touchSlop)
                ) {
                    dragging = true
                    // super.onTouchEvent is not called while dragging (see below), so the
                    // long-press check View scheduled on ACTION_DOWN is cancelled here.
                    cancelLongPress()
                }
                if (dragging) {
                    translationX = clampTranslation(dx, left, width, (parent as? View)?.width)
                    translationY = clampTranslation(dy, top, height, (parent as? View)?.height)
                    consumed = true
                }
            }

            MotionEvent.ACTION_UP -> consumed = dragging
        }
        return consumed || super.onTouchEvent(event)
    }

    private val touchSlop: Int
        get() = android.view.ViewConfiguration.get(context).scaledTouchSlop

    companion object {
        /**
         * Limits a drag so the control stays inside its parent: [start] + the result stays
         * between 0 and [parentSize] - [size]. Without a measured parent the drag is not limited.
         */
        fun clampTranslation(translation: Float, start: Int, size: Int, parentSize: Int?): Float {
            if (parentSize == null || parentSize <= 0) return translation
            val min = -start.toFloat()
            val max = (parentSize - size - start).toFloat().coerceAtLeast(min)
            return translation.coerceIn(min, max)
        }

        fun visibilityFor(captureActive: Boolean): Int = if (captureActive) View.VISIBLE else View.GONE
    }
}
