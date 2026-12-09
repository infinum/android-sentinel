package com.infinum.sentinel.ui.annotations

import android.content.Context
import androidx.lifecycle.viewModelScope
import com.infinum.sentinel.R
import com.infinum.sentinel.annotations.AnnotationExporter
import com.infinum.sentinel.annotations.SentinelAnnotation
import com.infinum.sentinel.data.sources.memory.annotations.AnnotationCache
import com.infinum.sentinel.ui.shared.base.BaseChildViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import me.tatarka.inject.annotations.Inject

@Inject
internal class AnnotationsViewModel(
    private val cache: AnnotationCache,
    private val exporter: AnnotationExporter,
) : BaseChildViewModel<AnnotationsState, AnnotationsEvent>() {
    private val exportMessage = MutableStateFlow<String?>(null)

    override fun data() {
        combine(cache.load(), cache.exporting, exportMessage) { annotations, isExporting, message ->
            AnnotationsState.Data(annotations, isExporting, message)
        }
            .onEach { setState(it) }
            .launchIn(viewModelScope)
    }

    fun exporterIcon(): Int = exporter.icon()

    fun exporterLabel(): Int = exporter.label()

    /** Arms capture and asks the screen to close so the live app is visible. */
    fun arm() =
        launch {
            cache.active.value = true
            emitEvent(AnnotationsEvent.CaptureArmed)
        }

    /** The screen showed [AnnotationsState.Data.exportMessage], so it is cleared. */
    fun exportMessageShown() {
        exportMessage.value = null
    }

    fun delete(id: String) = launch { cache.remove(id) }

    fun clear() = launch { cache.clear() }

    /**
     * Exports the notes that have not been sent yet, then marks them sent. Reports the
     * exporter's own status message, or the failure it threw.
     *
     * Only one export runs at a time, across every annotations screen, so a second tap or a
     * second screen cannot send the same batch twice. The shared flag is released when the job
     * completes, including when it is cancelled before its body runs, so a closed screen cannot
     * leave export disabled. Only the exported snapshot is marked sent: a note edited while the
     * export ran stays pending.
     */
    @Suppress("TooGenericExceptionCaught", "LabeledExpression")
    fun export(context: Context) {
        if (!cache.exporting.compareAndSet(expect = false, update = true)) return
        launchJob {
            try {
                val all = cache.load().value
                val pending = all.filterNot { it.isSent }
                if (pending.isEmpty()) {
                    val reason =
                        if (all.isEmpty()) R.string.sentinel_annotations_empty_export else R.string.sentinel_annotations_all_exported
                    exportMessage.value = context.getString(reason)
                    return@launchJob
                }
                val json = io { SentinelAnnotation.toExportJson(pending) }
                val message = exporter.export(context, json, pending.size)
                cache.markSent(pending)
                exportMessage.value = message
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                exportMessage.value = context.getString(R.string.sentinel_annotations_export_failed, error.message.orEmpty())
            }
        }.invokeOnCompletion { cache.exporting.value = false }
    }
}
