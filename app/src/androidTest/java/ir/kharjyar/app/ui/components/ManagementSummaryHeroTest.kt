package ir.kharjyar.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ManagementSummaryHeroTest {
    @get:Rule val compose = createComposeRule()

    @Test fun valuesAndBackActionAreAvailableInLightDarkAndRtl() {
        var dark by mutableStateOf(false)
        var backs = 0
        val largeValue = "۹۹۹٬۹۹۹٬۹۹۹٬۹۹۹ تومان"
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, 1.3f)) {
                MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
                    Column(Modifier.width(320.dp)) {
                        TextButton(onClick = { backs++ }) { ManagementBackIcon("بازگشت") }
                        ModernSummaryHero("وام و اقساط", "خلاصه وضعیت", Color(0xFF1B8F52), listOf(
                            SummaryMetric("مانده", largeValue, Color(0xFF1B8F52), Icons.Filled.Payments),
                            SummaryMetric("پرداخت‌شده", "۱۰۰ تومان", Color(0xFFCD3040), Icons.Filled.Savings)
                        ))
                    }
                }
            }
        }
        for (mode in listOf(false, true)) {
            compose.runOnIdle { dark = mode }
            compose.onNodeWithText(largeValue).assertExists()
            compose.onNodeWithText("پرداخت‌شده").assertExists()
            compose.onNodeWithContentDescription("بازگشت").performClick()
        }
        compose.runOnIdle { assertEquals(2, backs) }
    }
}
