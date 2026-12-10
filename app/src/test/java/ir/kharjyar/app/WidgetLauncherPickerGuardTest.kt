package ir.kharjyar.app

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test

class WidgetLauncherPickerGuardTest {
    @Test fun providerIsExportedNamedAndFitsFourColumnLaunchers() {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val manifest = factory.newDocumentBuilder().parse(File("src/main/AndroidManifest.xml"))
        val android = "http://schemas.android.com/apk/res/android"
        val receivers = manifest.getElementsByTagName("receiver")
        val receiver = (0 until receivers.length).map { receivers.item(it) as org.w3c.dom.Element }
            .single { it.getAttributeNS(android, "name") == ".widget.KharjYarWidgetReceiver" }
        assertEquals("true", receiver.getAttributeNS(android, "exported"))
        assertEquals("@string/widget_name", receiver.getAttributeNS(android, "label"))
        assertTrue(receiver.textContent.isNotEmpty() || receiver.getElementsByTagName("intent-filter").length > 0)
        assertEquals("android.appwidget.action.APPWIDGET_UPDATE", (receiver.getElementsByTagName("action").item(0) as org.w3c.dom.Element).getAttributeNS(android, "name"))
        assertEquals("@xml/widget_info", (receiver.getElementsByTagName("meta-data").item(0) as org.w3c.dom.Element).getAttributeNS(android, "resource"))
        val widget = factory.newDocumentBuilder().parse(File("src/main/res/xml/widget_info.xml")).documentElement
        assertEquals("4", widget.getAttributeNS(android, "targetCellWidth"))
        assertEquals("home_screen", widget.getAttributeNS(android, "widgetCategory"))
        assertEquals("@drawable/widget_picker_preview", widget.getAttributeNS(android, "previewImage"))
        assertEquals("@layout/widget_picker_preview", widget.getAttributeNS(android, "previewLayout"))
    }
}
