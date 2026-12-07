package com.infinum.sentinel.ui.annotations

import com.infinum.sentinel.annotations.SentinelAnnotation

internal sealed class AnnotationsState {
    data class Data(
        val annotations: List<SentinelAnnotation>,
        /** Whether an export is in flight. The export button stays disabled until it ends. */
        val isExporting: Boolean = false,
        /**
         * The last export's result, success or failure, until the screen shows it. It is state,
         * not an event, so a result that arrives while the screen is in the background is kept.
         */
        val exportMessage: String? = null,
    ) : AnnotationsState()
}
