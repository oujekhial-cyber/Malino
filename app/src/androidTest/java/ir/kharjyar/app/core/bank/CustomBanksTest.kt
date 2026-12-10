package ir.kharjyar.app.core.bank

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomBanksTest {
    @Test fun namesPersistAndBackupMergePreservesBothSets() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val old = CustomBanks.export(context)
        try {
            CustomBanks.restore(context, "{}")
            CustomBanks.add(context, "صندوق محلی", "aGVsbG8=")
            assertTrue(CustomBanks.names(context).contains("صندوق محلی"))
            val saved = CustomBanks.export(context)
            CustomBanks.restore(context, "{}")
            CustomBanks.restore(context, saved)
            assertTrue(CustomBanks.names(context).contains("صندوق محلی"))
            val merged = CustomBanks.mergeJson(saved, "{\"بانک دیگر\":\"bG9nbw==\"}")
            CustomBanks.restore(context, merged)
            assertEquals(2, CustomBanks.names(context).size)
        } finally { CustomBanks.restore(context, old) }
    }
}
