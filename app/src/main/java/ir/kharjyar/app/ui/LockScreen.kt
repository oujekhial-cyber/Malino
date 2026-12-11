package ir.kharjyar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Only the system authentication result unlocks; the backdrop contains no private data. */
@Composable
internal fun LockScreen(onUnlockRequest: () -> Unit, onDeviceCredentialRequest: () -> Unit) {
    LaunchedEffect(Unit) { onUnlockRequest() }
    val ink = Color(0xFF332746)
    val shape = RoundedCornerShape(32.dp)
    Box(Modifier.fillMaxSize().background(Color(0xFFF3E9EF))) {
        LockDashboardBackdrop()
        Box(Modifier.fillMaxSize().background(Color(0xFFF6EFF5).copy(alpha = .30f)))
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                    .shadow(22.dp, shape, ambientColor = Color(0xFF5C4D73), spotColor = Color(0xFF5C4D73))
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = .72f), Color(0xFFDCD1E3).copy(alpha = .72f), Color.White.copy(alpha = .62f))))
                    .border(1.5.dp, Color.White.copy(alpha = .85f), shape)
                    .padding(horizontal = 24.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(74.dp), tint = Color(0xFF765C91))
                Spacer(Modifier.height(22.dp))
                Text("ورود امن به خرج‌یار", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("با اثر انگشت، چهره یا رمز، پین و الگوی گوشی وارد شوید.",
                    style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .86f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF756497), Color(0xFFB46E85))))
                        .clickable(role = Role.Button, onClick = onUnlockRequest)
                        .testTag("lock-authenticate").padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("تأیید هویت و ورود", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .border(1.dp, ink.copy(alpha = .35f), RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onDeviceCredentialRequest)
                        .testTag("lock-device-credential").padding(horizontal = 12.dp, vertical = 13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("ورود با رمز یا الگوی گوشی", style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(20.dp))
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp), tint = ink.copy(alpha = .7f))
                Spacer(Modifier.height(6.dp))
                Text("اطلاعات مالی تا تأیید هویت نمایش داده نمی‌شوند",
                    style = MaterialTheme.typography.bodySmall, color = ink.copy(alpha = .78f), textAlign = TextAlign.Center)
            }
        }
    }
}

/** Dashboard-like shapes are deliberately synthetic: blur is not a security boundary. */
@Composable
private fun LockDashboardBackdrop() {
    val round = RoundedCornerShape(20.dp)
    Column(Modifier.fillMaxSize().clearAndSetSemantics {}.blur(16.dp)
        .background(Brush.verticalGradient(listOf(Color(0xFFF0C5D0), Color(0xFFF5F2F8), Color(0xFFE3DAED))))
        .padding(horizontal = 22.dp, vertical = 54.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(4) { Box(Modifier.size(22.dp).background(Color(0xFF786B8F), CircleShape)) }
        }
        Row(Modifier.fillMaxWidth().height(135.dp).background(Color.White.copy(alpha = .8f), round).padding(14.dp)) {
            Box(Modifier.width(105.dp).fillMaxSize(.95f).background(Color(0xFFD98F9D), round))
            Column(Modifier.weight(1f).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                repeat(3) { Box(Modifier.fillMaxWidth(if (it == 2) .6f else .9f).height(12.dp).background(Color(0xFF9D8FA9), round)) }
            }
        }
        repeat(3) {
            Row(Modifier.fillMaxWidth().height(106.dp).background(Color.White.copy(alpha = .8f), round).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(54.dp).background(if (it == 1) Color(0xFF8D7EA7) else Color(0xFFE1A4AC), round))
                Column(Modifier.weight(1f).padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.fillMaxWidth(.85f).height(10.dp).background(Color(0xFF9D8FA9), round))
                    Box(Modifier.fillMaxWidth(.55f).height(10.dp).background(Color(0xFFB9ACBC), round))
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            repeat(5) { Box(Modifier.size(28.dp).background(Color(0xFF8B7B98), CircleShape)) }
        }
    }
}
