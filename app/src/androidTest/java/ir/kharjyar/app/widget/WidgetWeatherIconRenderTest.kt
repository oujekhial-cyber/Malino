package ir.kharjyar.app.widget

import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.kharjyar.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercise actual vector rasterization and RemoteViews inflation on an Android device. */
@RunWith(AndroidJUnit4::class)
class WidgetWeatherIconRenderTest {
    @Test fun iconSizeAndVisibilityWorkAcrossAllLayouts() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val layouts = listOf(R.layout.w_split, R.layout.w_minimal, R.layout.w_panels, R.layout.w_royal)
        val icons = listOf(R.drawable.weather_sun, R.drawable.weather_moon, R.drawable.weather_cloud,
            R.drawable.weather_rain, R.drawable.weather_snow, R.drawable.weather_storm)
        for (icon in icons) {
            val small = weatherIconBitmap(context, icon, 12)
            val large = weatherIconBitmap(context, icon, 48)
            assertTrue(large.width > small.width)
            assertTrue((0 until large.width).any { x -> (0 until large.height).any { y -> large.getPixel(x, y) ushr 24 != 0 } })
        }
        for (layout in layouts) {
            val parent = FrameLayout(context)
            fun view(size: Int, visible: Boolean): View {
                val remote = RemoteViews(context.packageName, layout)
                remote.setImageViewBitmap(R.id.w_weather_icon, weatherIconBitmap(context, R.drawable.weather_sun, size))
                remote.setViewVisibility(R.id.w_weather_group, if (visible) View.VISIBLE else View.GONE)
                return remote.apply(context, parent)
            }
            val small = view(12, true).findViewById<ImageView>(R.id.w_weather_icon)
            val large = view(48, true).findViewById<ImageView>(R.id.w_weather_icon)
            assertTrue(large.drawable.intrinsicWidth > small.drawable.intrinsicWidth)
            assertNotEquals(0, large.drawable.intrinsicWidth)
            assertEquals(View.GONE, view(24, false).findViewById<View>(R.id.w_weather_group).visibility)
        }
    }
}
