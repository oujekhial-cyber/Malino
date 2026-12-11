package ir.kharjyar.app.weather

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherSelectionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    @Before @After fun clear() { context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE).edit().clear().commit() }

    @Test fun switchingProvinceForTheSameCityClearsCachedWeather() {
        WeatherService.setCity(context, "آبادان", "خوزستان")
        context.getSharedPreferences("weather_cache", Context.MODE_PRIVATE).edit().putString("temperature", "25°").commit()
        assertNotNull(WeatherService.cached(context))
        WeatherService.setCity(context, "آبادان", "تهران")
        assertEquals("تهران", WeatherService.province(context))
        assertEquals("آبادان", WeatherService.city(context))
        assertNull(WeatherService.cached(context))
    }
    @Test fun legacyCityRemainsAvailableWithoutProvince() {
        WeatherService.setCity(context, "تهران")
        assertEquals("تهران", WeatherService.city(context))
        assertNull(WeatherService.province(context))
    }
}
