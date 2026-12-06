package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.ui.theme.LocalAppSkin

/** Ripples expand away from the control and fade; the button itself stays easy to hit. */
@Composable internal fun PulsingVoiceButton(enabled: Boolean, onClick: () -> Unit) {
    val skin = LocalAppSkin.current
    val transition = rememberInfiniteTransition(label = "microphone-pulse")
    val phase by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "microphone-ripple")
    Box(Modifier.fillMaxWidth().height(126.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(126.dp).testTag("microphone-ripple")) {
            if (enabled) repeat(3) { index ->
                val progress = (phase + index / 3f) % 1f
                drawCircle(color = skin.accent.copy(alpha = (1f - progress) * .32f),
                    radius = size.minDimension * (.27f + progress * .22f), style = Stroke(width = (1.5f + 3f * (1f - progress)).dp.toPx()))
            }
        }
        Box(Modifier.size(72.dp).clip(CircleShape).background(if (enabled) skin.accent else skin.onBackdrop.copy(alpha = .2f))
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "گفتن با صدا", onClick = onClick)
            .testTag("voice-microphone"), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Mic, contentDescription = "گفتن با صدا", tint = if (enabled) skin.onHero else Color.Gray, modifier = Modifier.size(38.dp))
        }
    }
}
