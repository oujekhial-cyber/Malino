package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineCommandCatalogGuardTest {
    @Test fun catalogIsCheckedBeforeLegacyParsersAndRemoteFallback() {
        val source = File("src/main/java/ir/kharjyar/app/ui/screens/QuickAddScreen.kt").readText()
        val local = source.substring(source.indexOf("fun analyze(spoken"), source.indexOf("fun analyzeWithAi(spoken"))
        val remote = source.substring(source.indexOf("fun analyzeWithAi(spoken"))
        assertTrue(local.indexOf("offlineCommands.isExplicitlyNegated(input)") < local.indexOf("SettingsCommandParser.parse(input)?.let"))
        assertTrue(local.indexOf("CommandResult.Ambiguous") < local.indexOf("AppCommandRouter.featureAction(input)"))
        assertTrue(remote.indexOf("handleOfflineCatalog(spoken)") < remote.indexOf("ExperimentalPersianAi.interpretCommand"))
        assertTrue(source.contains("!offlineCommands.isOnlyPrivacyHideNegation(input)"))
        assertTrue(source.contains("برای ویرایش یا حذف، ابتدا مورد دقیق"))
        assertTrue(local.contains("offlineCommands.hasHypotheticalContext(input)"))
        assertTrue(remote.indexOf("parsed = null") < remote.indexOf("offlineCommands.isExplicitlyNegated(input)"))
        assertTrue(source.contains("handleSettingsCommand(it,false);return"))
    }
}
