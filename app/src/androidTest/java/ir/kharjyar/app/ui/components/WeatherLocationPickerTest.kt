package ir.kharjyar.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import ir.kharjyar.app.weather.IranianCity
import ir.kharjyar.app.weather.IranianProvince
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class WeatherLocationPickerTest {
    @get:Rule val compose = createComposeRule()
    @Test fun searchingAndChangingProvinceClearsSelectedCity() {
        val tehran = IranianProvince("تهران", "Tehran", listOf(IranianCity("تهران", 35.0, 51.0)))
        val kerman = IranianProvince("کرمان", "Kerman", listOf(IranianCity("کرمان", 30.0, 57.0)))
        var selectedCity: IranianCity? = null
        compose.setContent {
            var province by remember { mutableStateOf<IranianProvince?>(null) }
            var city by remember { mutableStateOf<IranianCity?>(null) }
            MaterialTheme {
                WeatherLocationPicker(listOf(tehran, kerman), province, city,
                    onProvinceSelected = { province = it; city = null; selectedCity = null },
                    onCitySelected = { city = it; selectedCity = it })
            }
        }
        compose.onNodeWithTag("weather-picker-شهر").assertIsNotEnabled()
        compose.onNodeWithTag("weather-picker-استان").performClick()
        compose.onNodeWithTag("weather-search-استان").performTextInput("ته")
        compose.onNodeWithText("کرمان").assertDoesNotExist()
        compose.onNodeWithText("تهران").performClick()
        compose.onNodeWithTag("weather-picker-شهر").performClick()
        compose.onNodeWithTag("weather-search-شهر").performTextInput("ته")
        compose.onNodeWithText("تهران").performClick()
        compose.onNodeWithTag("weather-picker-استان").performClick()
        compose.onNodeWithTag("weather-search-استان").performTextInput("كر")
        compose.onNodeWithText("کرمان").performClick()
        compose.runOnIdle { assertNull(selectedCity) }
    }
}
