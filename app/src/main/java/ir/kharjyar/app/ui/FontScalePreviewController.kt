package ir.kharjyar.app.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Keep drag updates in memory, then write once when the user finishes. */
internal class FontScalePreviewController(
    private val scope: CoroutineScope,
    private val savedValues: Flow<Int>,
    private val persist: suspend (Int) -> Unit
) {
    private val mutablePreview = MutableStateFlow<Int?>(null)
    val preview: StateFlow<Int?> = mutablePreview
    private var revision = 0L
    private var saveJob: Job? = null

    fun preview(value: Int) {
        revision++
        mutablePreview.value = value.coerceIn(85, 130)
    }

    fun commit() {
        val value = mutablePreview.value ?: return
        val savingRevision = ++revision
        saveJob?.cancel()
        saveJob = scope.launch {
            try {
                persist(value)
                // Keep the preview until AppRoot can observe the persisted value, avoiding a flash
                // back to the old size. Never leave a stale preview if another writer wins the race.
                withTimeoutOrNull(3_000) { savedValues.first { it == value } }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The saved setting remains authoritative if writing fails.
            } finally {
                if (revision == savingRevision) mutablePreview.value = null
            }
        }
    }
}
