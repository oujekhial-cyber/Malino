package ir.kharjyar.app.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FontScalePreviewControllerTest {
    @Test fun `drag previews immediately without writing until committed`() = runTest {
        val saved = MutableStateFlow(100)
        val writes = mutableListOf<Int>()
        val controller = FontScalePreviewController(this, saved) { value -> writes.add(value); saved.value = value }
        controller.preview(113)
        assertEquals(113, controller.preview.value)
        assertTrue(writes.isEmpty())
        controller.preview(200)
        assertEquals(130, controller.preview.value)
        controller.commit()
        runCurrent()
        assertEquals(listOf(130), writes)
        assertEquals(130, saved.value)
        assertNull(controller.preview.value)
    }

    @Test fun `older save completion cannot discard a newer drag`() = runTest {
        val saved = MutableStateFlow(100)
        val writes = mutableListOf<Int>()
        val controller = FontScalePreviewController(this, saved) { writes.add(it) }
        controller.preview(105)
        controller.commit()
        runCurrent()
        controller.preview(120)
        saved.value = 105
        runCurrent()
        assertEquals(120, controller.preview.value)
        controller.commit()
        runCurrent()
        assertEquals(listOf(105, 120), writes)
        assertEquals(120, controller.preview.value)
        saved.value = 120
        runCurrent()
        assertNull(controller.preview.value)
    }

    @Test fun `failed save clears temporary preview`() = runTest {
        val controller = FontScalePreviewController(this, MutableStateFlow(100)) { error("write failed") }
        controller.preview(85)
        controller.commit()
        runCurrent()
        assertNull(controller.preview.value)
    }
}
