package ir.kharjyar.app

import ir.kharjyar.app.weather.IranCityCatalog
import ir.kharjyar.app.weather.placeStartsWith
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class IranCityCatalogTest {
    private val provinces by lazy { IranCityCatalog.parse(File("src/main/assets/weather/iran_cities.json").readText()) }

    @Test fun catalogContainsAllProvincesAndTheirCities() {
        assertEquals(31, provinces.size)
        assertTrue(provinces.sumOf { it.cities.size } >= 1100)
        assertTrue(provinces.all { it.cities.isNotEmpty() })
        assertEquals(provinces.size, provinces.map { it.name }.distinct().size)
        assertNotNull(IranCityCatalog.find(provinces, "تهران", "تهران"))
        assertNotNull(IranCityCatalog.find(provinces, "مشهد", "خراسان رضوی"))
        assertNull(IranCityCatalog.find(provinces, "مشهد", "تهران"))
        assertTrue(provinces.flatMap { it.cities }.all { city ->
            (city.latitude == null && city.longitude == null) ||
                (city.latitude != null && city.longitude != null && city.latitude in 24.0..41.0 && city.longitude in 43.0..64.0)
        })
    }
    @Test fun prefixSearchHandlesPersianKeyboardsAndNeverMatchesSubstring() {
        assertTrue(placeStartsWith("آذربایجان شرقی", "اذر"))
        assertTrue(placeStartsWith("کرمانشاه", "كرمان"))
        assertTrue(placeStartsWith("بندر عباس", "بندرع"))
        assertTrue(placeStartsWith("کیانشهر", "كيان"))
        assertTrue(placeStartsWith("تِهران", "ته"))
        assertFalse(placeStartsWith("کرمانشاه", "شاه"))
        assertTrue(placeStartsWith("تهران", ""))
    }
    @Test fun savedNameOnlyIsNotResolvedToTheWrongProvince() {
        val grouped = provinces.flatMap { p -> p.cities.map { it.name to p } }.groupBy({ it.first }, { it.second })
        val sameName = grouped.entries.first { it.value.size > 1 }
        assertNull(IranCityCatalog.find(provinces, sameName.key, null))
        val first = sameName.value.first()
        val second = sameName.value[1]
        val city1 = IranCityCatalog.find(provinces, sameName.key, first.name)!!
        val city2 = IranCityCatalog.find(provinces, sameName.key, second.name)!!
        assertNotEquals(city1.province.name, city2.province.name)
        assertNotEquals(city1.city.latitude to city1.city.longitude, city2.city.latitude to city2.city.longitude)
    }
    @Test fun provinceAndWeatherSelectionAreBackedUpAndUsedTogether() {
        val prefs = File("src/main/java/ir/kharjyar/app/data/prefs/SettingsRepository.kt").readText()
        val service = File("src/main/java/ir/kharjyar/app/weather/WeatherService.kt").readText()
        assertTrue(prefs.contains("\"weather_province\" to"))
        assertTrue(prefs.contains("map[\"weather_province\"]"))
        assertTrue(service.contains("IranCityCatalog.find(IranCityCatalog.load(context), requested, it)"))
        assertTrue(service.contains("province(context) == requestedProvince"))
        assertTrue(service.contains("if (force) null else cached(context)"))
    }
}
