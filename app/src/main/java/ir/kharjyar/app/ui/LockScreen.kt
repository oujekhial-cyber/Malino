package ir.kharjyar.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The system prompt performs authentication; this screen never renders private app data. */
@Composable
internal fun LockScreen(onUnlockRequest: () -> Unit) {
    LaunchedEffect(Unit) { onUnlockRequest() }
    val ink = Color(0xFF332746)
    val shape = RoundedCornerShape(34.dp)
    Box(
        Modifier.fillMaxSize()
            .background(Brush.linearGradient(listOf(Color(0xFFF3CBD2), Color(0xFFB7A5C5), Color(0xFF8276A8))))
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Abstract decoration only: no financial values are composed behind the lock.
        Box(Modifier.align(Alignment.TopStart).padding(24.dp).size(130.dp)
            .background(Color.White.copy(alpha = .10f), CircleShape))
        Box(Modifier.align(Alignment.BottomEnd).padding(20.dp).size(190.dp)
            .background(Color(0xFFF8CAD1).copy(alpha = .16f), CircleShape))
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                    .shadow(18.dp, shape)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFFF8E4E9), Color(0xFFD5C7DE), Color(0xFFC2B6D0))))
                    .border(1.dp, Color.White.copy(alpha = .65f), shape)
                    .padding(horizontal = 24.dp, vertical = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.size(104.dp).background(Color.White.copy(alpha = .35f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = .6f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Fingerprint, contentDescription = null, modifier = Modifier.size(68.dp), tint = Color(0xFF765C91))
                }
                Spacer(Modifier.height(24.dp))
                Text("ورود امن به خرج‌یار", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, color = ink, textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text("برای ورود، هویت خود را با اثر انگشت، چهره یا رمز دستگاه تأیید کنید.",
                    style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .86f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(26.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(Color(0xFF756497), Color(0xFFB46E85))))
                        .clickable(role = Role.Button, onClick = onUnlockRequest)
                        .testTag("lock-authenticate")
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("تأیید هویت و ورود", style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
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
