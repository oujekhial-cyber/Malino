package ir.kharjyar.app.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetPickerRegistrationTest {
    @Test fun installedProviderIsVisibleToAndroidWidgetManager() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val component = ComponentName(context, KharjYarWidgetReceiver::class.java)
        val provider = AppWidgetManager.getInstance(context).installedProviders.firstOrNull { it.provider == component }
        assertNotNull("Widget provider must be registered", provider)
        provider!!
        assertTrue(provider.widgetCategory and android.appwidget.AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0)
        assertEquals(4, provider.targetCellWidth)
        assertTrue(provider.previewImage != 0)
    }
}
