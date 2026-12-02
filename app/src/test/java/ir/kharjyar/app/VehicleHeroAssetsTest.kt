package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleHeroAssetsTest {
    @Test fun everyNewModelHasAValidBundledImageAndTheGenericFallbackRemains() {
        val screen = File("src/main/java/ir/kharjyar/app/ui/screens/VehiclesScreen.kt").readText()
        val assets = mapOf(
            "PEUGEOT_207" to "207", "QUICK" to "quick", "TARA" to "tara", "SAINA_S" to "saina",
            "X55_PRO" to "x55pro", "JAC_S5" to "jacs5", "TIGGO_7_PRO" to "tiggo7pro",
            "ARRIZO_6_PRO" to "arrizo6pro", "FIDELITY_PRIME" to "fidelityprime",
            "PEUGEOT_206_SD" to "206sd", "SOREN_PLUS" to "sorenplus", "TIBA_2" to "tiba2",
            "TONDAR_90" to "tondar90", "DENA_BASE" to "denabase", "TIGGO_8_PRO_MAX" to "tiggo8promax",
            "DIGNITY_PRIME" to "dignityprime", "LAMARI_EAMA" to "lamarieama", "JAC_J4" to "jacj4",
            "HONDA_CG125" to "cg125", "BAJAJ_NS200" to "ns200",
            "YAMAHA_NMAX155" to "nmax155", "HONDA_CLICK150" to "click150",
            "TAXI_SAMAND" to "taxi_samand", "TAXI_PRIDE_131" to "taxi_pride", "TAXI_PEUGEOT_405" to "taxi_405"
        )
        assets.forEach { (model, file) ->
            assertTrue(model, screen.contains("VehicleHeroModel.$model -> R.drawable.vehicle_hero_$file"))
            val image = File("src/main/res/drawable-nodpi/vehicle_hero_$file.webp")
            assertTrue(file, image.isFile && image.length() > 1000)
            val header = image.inputStream().use { stream -> ByteArray(12).also { stream.read(it) } }
            assertTrue(file, String(header, 0, 4, Charsets.US_ASCII) == "RIFF" && String(header, 8, 4, Charsets.US_ASCII) == "WEBP")
        }
        val generic = File("src/main/res/drawable-nodpi/vehicle_hero_generic_car.webp")
        assertTrue(generic.isFile && generic.length() > 1000)
        val header = generic.inputStream().use { stream -> ByteArray(12).also { stream.read(it) } }
        assertTrue(String(header, 0, 4, Charsets.US_ASCII) == "RIFF" && String(header, 8, 4, Charsets.US_ASCII) == "WEBP")
        assertTrue(screen.contains("if (genericCar) R.drawable.vehicle_hero_generic_car else R.drawable.vehicle_detail_road"))
        assertTrue(screen.contains("hero == null && !genericCar"))
        assertTrue(screen.contains("vehicleHeroForDisplay(vehicle.title, vehicle.vehicleType)"))
        assertTrue(screen.contains("تصویر نمونه"))
    }
}
