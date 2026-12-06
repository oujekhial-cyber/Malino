package ir.kharjyar.app.widget

import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.kharjyar.app.R
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetFreePlacementRenderTest {
    @Test fun remoteViewsMeasureAndPlaceIndividualRowsWithoutOverlap() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val density = context.resources.displayMetrics.density
        val remote = RemoteViews(context.packageName, R.layout.w_free)
        remote.setTextViewText(R.id.w_title, "خرج‌یار")
        remote.setTextViewText(R.id.w_jalali, "یکشنبه ۱۵ آذر")
        remote.setTextViewText(R.id.w_weather, "تهران ۲۴°")
        remote.setTextViewText(R.id.w_label_1, "واریز مهر")
        remote.setTextViewText(R.id.w_value_1, "۵٬۸۷۰٬۰۰۰")
        remote.setTextViewText(R.id.w_label_2, "برداشت مهر")
        remote.setTextViewText(R.id.w_value_2, "۳٬۲۵۰٬۰۰۰")
        WidgetRenderer.applyFreePlacement(context, remote, FreeWidgetPlacement.default, 400f, 200f)
        val view = remote.apply(context, FrameLayout(context))
        val w = (400f * density).toInt(); val h = (200f * density).toInt()
        view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
        view.layout(0, 0, w, h)
        assertEquals(View.GONE, view.findViewById<View>(R.id.w_too_small).visibility)
        val parts = listOf(R.id.w_app_area, R.id.w_clock_area, R.id.w_dates_area, R.id.w_weather_group, R.id.w_row_1, R.id.w_row_2, R.id.w_refresh).map { view.findViewById<View>(it) }
        assertTrue(parts.all { it.measuredWidth > 0 && it.measuredHeight > 0 })
        for (a in parts.indices) for (b in a + 1 until parts.size) {
            val x = parts[a]; val y = parts[b]
            assertTrue("overlap: ${x.id} and ${y.id}", x.right <= y.left || y.right <= x.left || x.bottom <= y.top || y.bottom <= x.top)
        }
        assertTrue(view.findViewById<View>(R.id.w_app_area).width < w * .44f)
        assertTrue(view.findViewById<View>(R.id.w_row_1).height < h * .30f)
    }
}
