package ir.kharjyar.app.ui.screens

import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import ir.kharjyar.app.data.db.VehicleEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class VehicleHeroReadabilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun longNamesAndBackStayReadableForCarsAndMotorcycles() {
        val motorcycle = mutableStateOf(false)
        val title = "موتورسیکلت یا خودروی نمونه با نام بسیار طولانی برای بررسی نمایش کامل"
        var backs = 0
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, 1.4f)) {
                MaterialTheme {
                    Box(Modifier.width(280.dp)) {
                        VehicleDetailHero(VehicleEntity(title = title, plate = "", vehicleType = if (motorcycle.value) "موتورسیکلت" else "خودرو سواری"), Color.Green) { backs++ }
                    }
                }
            }
        }
        for (isMotorcycle in listOf(false, true)) {
            compose.runOnIdle { motorcycle.value = isMotorcycle }
            compose.onNodeWithText("تصویر نمونه").assertIsDisplayed()
            compose.onNodeWithText(title).assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithTag("vehicle-hero-title").performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(1, layouts.size)
            assertFalse(layouts.single().hasVisualOverflow)
            compose.onNodeWithContentDescription("بازگشت به فهرست پلاک‌ها").performClick()
        }
        compose.runOnIdle { assertEquals(2, backs) }
    }
}
