package ir.kharjyar.app

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetWeatherIconSettingsTest {
    @Test fun `icon size is independent persisted reset and backed up`() {
        val prefs = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/WidgetSettingsScreen.kt").readText()
        val renderer = File("src/main/java/ir/kharjyar/app/widget/KharjYarWidget.kt").readText()
        val preview = File("src/main/java/ir/kharjyar/app/ui/components/WidgetPreview.kt").readText()
        listOf("widgetWeatherIconSize: Int = 24", "setWidgetWeatherIconSize", "p.remove(Keys.WIDGET_WEATHER_ICON_SIZE)",
            "\"widget_weather_icon_size\" to s.widgetWeatherIconSize.toString()", "Keys.WIDGET_WEATHER_ICON_SIZE,12..48").forEach { assertTrue(it, prefs.contains(it)) }
        assertTrue(screen.contains("WEATHER_ICON(\"آیکون وضعیت هوا\")"))
        assertTrue(screen.contains("setWidgetWeatherIconSize(v)"))
        assertTrue(screen.contains("if(element==WidgetElement.WEATHER_ICON) 12..48"))
        assertTrue(screen.contains("if(element!=WidgetElement.WEATHER_ICON) ComboBox"))
        assertTrue(preview.contains("opts.weatherIconSize.coerceIn(12, 48).dp"))
        assertTrue(renderer.contains("weatherIconBitmap(context, weatherIcon, settings.widgetWeatherIconSize)"))
        assertTrue(renderer.contains("setTextViewTextSize(R.id.w_weather, sp, settings.widgetDateSize.toFloat())"))
        assertTrue(renderer.contains("R.id.w_weather_group, if (settings.widgetShowDates) visible else gone"))
    }

    @Test fun `all remote views contain a weather image and text in their shared group`() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val android = "http://schemas.android.com/apk/res/android"
        for (layout in listOf("split", "minimal", "panels", "royal")) {
            val document = factory.newDocumentBuilder().parse(File("src/main/res/layout/w_$layout.xml"))
            val groups = document.getElementsByTagName("LinearLayout")
            val group = (0 until groups.length).map { groups.item(it) as org.w3c.dom.Element }
                .single { it.getAttributeNS(android, "id") == "@+id/w_weather_group" }
            val children = (0 until group.childNodes.length).map { group.childNodes.item(it) }
                .filterIsInstance<org.w3c.dom.Element>()
            assertEquals(listOf("@+id/w_weather", "@+id/w_weather_icon"), children.map { it.getAttributeNS(android, "id") })
            assertEquals("ImageView", children.last().tagName)
        }
    }
}
