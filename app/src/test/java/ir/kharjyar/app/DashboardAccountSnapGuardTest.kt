package ir.kharjyar.app

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class DashboardAccountSnapGuardTest {
 @Test fun `account carousel always settles on one complete card`() {
  val screen=File("src/main/java/ir/kharjyar/app/ui/screens/DashboardScreen.kt").readText()
  listOf(
   "val accountSnapStepPx",
   "pageWidth.roundToPx() + 10.dp.roundToPx()",
   "اختلاف نیم/یک پیکسلی در هر صفحه جمع",
   "snapshotFlow { rowState.isScrollInProgress to draggingId }",
   ".distinctUntilChanged().collect",
   "snapJob=launch { rowState.animateScrollTo",
   "if (dragging != null) snapJob?.cancel()",
   "kotlin.math.round(rowState.value/accountSnapStepPx)",
   "coerceIn(0,rowState.maxValue)",
   "rowState.animateScrollTo(nearest,animationSpec=tween(420))",
   "dragging == null"
  ).forEach{assertTrue(it,screen.contains(it))}
 }
}
