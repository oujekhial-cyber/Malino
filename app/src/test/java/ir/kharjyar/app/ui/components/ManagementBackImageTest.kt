package ir.kharjyar.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class ManagementBackImageTest {
    @Test fun pointsBackInBothLayoutDirections() {
        assertEquals(Icons.Filled.ArrowForward, managementBackImage(LayoutDirection.Rtl))
        assertEquals(Icons.Filled.ArrowBack, managementBackImage(LayoutDirection.Ltr))
    }
}
