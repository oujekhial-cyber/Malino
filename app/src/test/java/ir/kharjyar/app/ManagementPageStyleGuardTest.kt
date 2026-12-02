package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManagementPageStyleGuardTest {
    @Test fun managementPagesShareStyleAndDirectionAwareBackIcons() {
        val screens = listOf("DebtsScreen.kt", "LoansScreen.kt", "ChecksScreen.kt", "AssetsScreen.kt", "RemindersScreen.kt", "CivicCenterScreen.kt")
        screens.forEach { name ->
            val text = File("src/main/java/ir/kharjyar/app/ui/screens/$name").readText()
            assertTrue(name, text.contains("ModernSummaryHero(") && text.contains("managementPageBackground()"))
            assertTrue(name, text.contains("ManagementBackIcon("))
            assertFalse(name, text.contains("Icon(Icons.Filled.ArrowBack"))
        }
        val source = File("src/main/java/ir/kharjyar/app/ui/components/ModernSummaryHero.kt").readText()
        assertTrue(source.contains("LayoutDirection.Rtl") && source.contains("Icons.Filled.ArrowForward"))
        assertTrue(source.contains("metrics.chunked(columns)") && source.contains("metric.value"))
        assertFalse(source.contains("maxLines=1"))
    }
}
