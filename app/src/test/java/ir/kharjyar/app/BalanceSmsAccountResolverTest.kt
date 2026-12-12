package ir.kharjyar.app

import ir.kharjyar.app.core.sms.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class BalanceSmsAccountResolverTest {
    private val accounts = listOf(
        MatchableAccount(1, "", "240430659182671", "", "6037997512341234"),
        MatchableAccount(2, "", "010123456789", "", "6104337890129876")
    )
    private fun resolve(body: String, accounts: List<MatchableAccount> = this.accounts, mappings: List<SenderMapping> = emptyList()) =
        BalanceSmsAccountResolver.resolve("BANK", body, accounts, mappings)

    @Test fun `matches labelled and masked identifiers`() {
        assertEquals(AccountMatch.Single(1), resolve("برداشت از حساب 2404.306.5918267.1 مانده 500000 ریال"))
        assertEquals(AccountMatch.Single(1), resolve("کارت 6037****1234 مانده 500000"))
    }
    @Test fun `amount date and generic sender never identify account`() {
        assertEquals(AccountMatch.Unknown, resolve("مانده 123456789 ریال تاریخ 1403/01/01", mappings = listOf(SenderMapping(1, 1, "BANK", ""))))
        assertEquals(AccountMatch.Unknown, resolve("مانده 123456789 ریال", mappings = listOf(SenderMapping(1, 1, "BANK", "123456789"))))
    }
    @Test fun `shared suffix and conflicting hints stay ambiguous`() {
        val shared = accounts + MatchableAccount(3, "", "99991234", "", "")
        assertTrue(resolve("کارت *1234 مانده 500000", shared) is AccountMatch.Ambiguous)
        assertTrue(resolve("کارت 6037****1234", mappings = listOf(SenderMapping(1, 2, "BANK", "1234"))) is AccountMatch.Ambiguous)
    }
    @Test fun `masked prefix and suffix must agree with same identifier`() {
        assertEquals(AccountMatch.Unknown, resolve("کارت 6037****9876 مانده 500000"))
    }
    @Test fun `scan and UI safety guards`() {
        val service = File("src/main/java/ir/kharjyar/app/core/sms/BankBalanceRefreshService.kt").readText()
        val dashboard = File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
        val card = File("src/main/java/ir/kharjyar/app/ui/components/BankCard.kt").readText()
        assertFalse(service.contains("scanned<500"))
        assertTrue(service.contains("bankName.isNotBlank()"))
        assertTrue(dashboard.contains("accountDao.allOnce()"))
        assertTrue(dashboard.contains("saveBalanceSnapshotIfNewer"))
        assertTrue(card.contains("if (showingFront) Column("))
        assertTrue(card.contains("if (!showingFront) Column("))
    }
}
