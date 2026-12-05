package ir.kharjyar.app.widget

import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.kharjyar.app.R
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetFreePlacementRenderTest {
    @Test fun remoteViewsPlaceAllPartsWithoutOverlapInBothSizes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val density = context.resources.displayMetrics.density
        for ((width, height) in listOf(250f to 110f, 400f to 200f)) {
            val remote = RemoteViews(context.packageName, R.layout.w_free)
            WidgetRenderer.applyFreePlacement(remote, FreeWidgetPlacement.default, width, height)
            val view = remote.apply(context, FrameLayout(context))
            val w = (width * density).toInt(); val h = (height * density).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, w, h)
            val parts = listOf(R.id.w_app_area, R.id.w_clock_area, R.id.w_dates_area, R.id.w_weather_group, R.id.w_values_area, R.id.w_refresh).map { view.findViewById<View>(it) }
            for (a in parts.indices) for (b in a+1 until parts.size) {
                val x = parts[a]; val y = parts[b]
                assertTrue("overlap: ${x.id} and ${y.id}", x.right <= y.left || y.right <= x.left || x.bottom <= y.top || y.bottom <= x.top)
            }
        }
    }
}
