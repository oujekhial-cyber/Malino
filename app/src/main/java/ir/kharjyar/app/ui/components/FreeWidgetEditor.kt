package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kharjyar.app.R
import ir.kharjyar.app.data.prefs.AppSettings
import ir.kharjyar.app.ui.theme.LocalAppSkin
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.widget.FreeWidgetPlacement
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The editor uses physical coordinates, even in the RTL settings screen. */
@Composable
fun FreeWidgetEditor(placement: FreeWidgetPlacement, settings: AppSettings, onChanged: (FreeWidgetPlacement) -> Unit) {
    val skin = LocalAppSkin.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(250f / 110f)
                .clip(RoundedCornerShape(20.dp)).background(skin.cardColor.copy(alpha = (settings.widgetOpacity / 100f).coerceAtLeast(.3f)))
                .border(1.dp, skin.accent.copy(alpha = .6f), RoundedCornerShape(20.dp))
                .onSizeChanged { canvasSize = it }
        ) {
            val width = maxWidth; val height = maxHeight
            FreeWidgetPart.entries.forEach { part ->
                val point = placement.points.getValue(part)
                var delta by remember(part) { mutableStateOf(Offset.Zero) }
                var dragging by remember(part) { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                var returnJob by remember(part) { mutableStateOf<Job?>(null) }
                val proposed = if (canvasSize.width > 0 && canvasSize.height > 0)
                    placement.move(part, point.x + delta.x / canvasSize.width, point.y + delta.y / canvasSize.height) else placement
                val invalid = dragging && delta != Offset.Zero && proposed == placement
                Box(
                    Modifier.absoluteOffset { IntOffset((point.x * canvasSize.width + delta.x).roundToInt(), (point.y * canvasSize.height + delta.y).roundToInt()) }
                        .size(width * part.width, height * part.height)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (invalid) Color.Red.copy(alpha = .18f) else if (dragging) skin.accent.copy(alpha = .2f) else Color.Transparent)
                        .border(if (dragging) 1.5.dp else .5.dp, if (invalid) Color.Red else skin.accent.copy(alpha = .5f), RoundedCornerShape(6.dp))
                        .pointerInput(part, placement, canvasSize) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { returnJob?.cancel(); dragging = true; delta = Offset.Zero },
                                onDragCancel = { delta = Offset.Zero; dragging = false },
                                onDragEnd = {
                                    val result = if (canvasSize.width > 0 && canvasSize.height > 0)
                                        placement.move(part, point.x + delta.x / canvasSize.width, point.y + delta.y / canvasSize.height) else placement
                                    if (result != placement) { delta = Offset.Zero; dragging = false; onChanged(result) }
                                    else {
                                        val from = delta; dragging = false
                                        returnJob = scope.launch { animate(1f, 0f, animationSpec = tween(180)) { value, _ -> delta = from * value } }
                                    }
                                }
                            ) { change, amount -> change.consume(); delta += amount }
                        },
                    contentAlignment = Alignment.Center
                ) { FreePartContent(part, settings) }
            }
        }
    }
}

@Composable private fun FreePartContent(part: FreeWidgetPart, settings: AppSettings) {
    val skin = LocalAppSkin.current
    Column(Modifier.fillMaxSize().padding(2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        when (part) {
            FreeWidgetPart.TITLE -> if (settings.widgetShowTitle) {
                Text("خرج‌یار", color = skin.accent, fontWeight = FontWeight.Bold, fontSize = settings.widgetTitleSize.sp, maxLines = 1)
                Box(Modifier.width(35.dp).height(1.dp).background(skin.accent))
            }
            FreeWidgetPart.CLOCK -> if (settings.widgetShowClock) Text("۲۰:۵۶", color = skin.bigNumberColor, fontWeight = FontWeight.Bold, fontSize = settings.widgetClockSize.sp, maxLines = 1)
            FreeWidgetPart.DATES -> if (settings.widgetShowDates) {
                Text("یکشنبه ۱۵ آذر", color = skin.onBackdrop, fontSize = settings.widgetDateSize.sp, maxLines = 1, overflow = TextOverflow.Clip)
                Text("22 Sept 2026", color = skin.onBackdrop, fontSize = (settings.widgetDateSize - 1).sp, maxLines = 1)
            }
            FreeWidgetPart.WEATHER -> if (settings.widgetShowDates) {
                Text("تهران  ۲۴°", color = skin.onBackdrop, fontSize = settings.widgetDateSize.sp, maxLines = 1)
                Image(painterResource(R.drawable.weather_sun), null, Modifier.size(settings.widgetWeatherIconSize.dp))
            }
            FreeWidgetPart.VALUES -> {
                listOf("واریز  ۵٬۸۷۰٬۰۰۰", "برداشت  ۳٬۲۵۰٬۰۰۰").forEach { text ->
                    Text(if (settings.widgetShowNumbers) text else "••••", color = skin.onBackdrop, fontSize = settings.widgetValueSize.sp, maxLines = 1, overflow = TextOverflow.Clip)
                }
            }
            FreeWidgetPart.REFRESH -> Icon(Icons.Filled.Refresh, contentDescription = "بروزرسانی", tint = skin.accent, modifier = Modifier.fillMaxSize())
        }
    }
}
