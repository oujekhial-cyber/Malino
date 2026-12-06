package ir.kharjyar.app.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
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
import ir.kharjyar.app.data.prefs.WidgetContent
import ir.kharjyar.app.ui.theme.LocalAppSkin
import ir.kharjyar.app.widget.FreeSize
import ir.kharjyar.app.widget.FreeWidgetPart
import ir.kharjyar.app.widget.FreeWidgetPlacement
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

/** Measured content bounds are both the drag handles and the collision rectangles. */
@Composable
fun FreeWidgetEditor(placement: FreeWidgetPlacement, settings: AppSettings, onFitChanged: (Boolean) -> Unit, selected: FreeWidgetPart? = null, onSelect: (FreeWidgetPart, Boolean) -> Unit = { _, _ -> }, onReflow: ((FreeWidgetPlacement) -> Unit)? = null, onChanged: (FreeWidgetPlacement) -> Unit) {
    val skin = LocalAppSkin.current
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val measured = remember { mutableStateMapOf<FreeWidgetPart, IntSize>() }
    val parts = FreeWidgetPart.entries.filter { part -> when (part) {
        FreeWidgetPart.TITLE -> settings.widgetShowTitle
        FreeWidgetPart.CLOCK -> settings.widgetShowClock
        FreeWidgetPart.DATES, FreeWidgetPart.WEATHER -> settings.widgetShowDates
        FreeWidgetPart.VALUE2 -> settings.widgetContent == WidgetContent.SUMMARY || settings.widgetContent == WidgetContent.RECENT
        FreeWidgetPart.VALUE3 -> settings.widgetContent == WidgetContent.SUMMARY && settings.defaultAccountId != null
        else -> true
    } }
    val sizes = if (canvasSize.width > 0 && canvasSize.height > 0) parts.mapNotNull { part ->
        measured[part]?.takeIf { it.width > 0 && it.height > 0 }?.let {
            // One pixel of breathing room avoids rounding collisions at the widget host.
            part to FreeSize((it.width + 1f) / canvasSize.width, (it.height + 1f) / canvasSize.height)
        }
    }.toMap() else emptyMap()
    val ready = sizes.size == parts.size
    val fitted = if (ready) placement.fit(sizes) else null
    LaunchedEffect(ready, fitted, placement) {
        onFitChanged(ready && fitted != null)
        if (fitted != null && fitted != placement) (onReflow ?: onChanged)(fitted)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().heightIn(min = 230.dp).aspectRatio(1.45f, matchHeightConstraintsFirst = true)
                .clip(RoundedCornerShape(20.dp)).background(skin.cardColor.copy(alpha = (settings.widgetOpacity / 100f).coerceAtLeast(.3f)))
                .border(1.dp, skin.accent.copy(alpha = .6f), RoundedCornerShape(20.dp))
                .onSizeChanged { canvasSize = it }
        ) {
            Canvas(Modifier.matchParentSize()) {
                val gap = 12.dp.toPx()
                val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()))
                var x = gap
                while (x < size.width) { drawLine(skin.onBackdrop.copy(alpha = .10f), Offset(x, 0f), Offset(x, size.height), strokeWidth = .5.dp.toPx(), pathEffect = dash); x += gap }
                var y = gap
                while (y < size.height) { drawLine(skin.onBackdrop.copy(alpha = .10f), Offset(0f, y), Offset(size.width, y), strokeWidth = .5.dp.toPx(), pathEffect = dash); y += gap }
            }
            parts.forEach { part ->
                val point = placement.points.getValue(part)
                var delta by remember(part) { mutableStateOf(Offset.Zero) }
                var dragging by remember(part) { mutableStateOf(false) }
                val scope = rememberCoroutineScope()
                var returnJob by remember(part) { mutableStateOf<Job?>(null) }
                val proposed = if (ready) placement.move(part, point.x + delta.x / canvasSize.width, point.y + delta.y / canvasSize.height, sizes) else placement
                val invalid = dragging && delta != Offset.Zero && proposed == placement
                Box(
                    Modifier.absoluteOffset { IntOffset((point.x * canvasSize.width + delta.x).roundToInt(), (point.y * canvasSize.height + delta.y).roundToInt()) }
                        .onSizeChanged { measured[part] = it }
                        .background(if (invalid) Color.Red.copy(alpha = .18f) else if (dragging) skin.accent.copy(alpha = .18f) else Color.Transparent)
                        .border(if (dragging || part == selected) 1.5.dp else .5.dp, if (invalid) Color.Red else skin.accent.copy(alpha = if (part == selected) .85f else .3f), RoundedCornerShape(3.dp))
                        .testTag("widget-part-${part.name}")
                        .pointerInput(part) {
                            // Observe the touch without consuming it: long-press dragging and scrolling
                            // must remain available, and child labels can refine the selection on tap.
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onSelect(part, false)
                                waitForUpOrCancellation()
                            }
                        }
                        .pointerInput(part, placement, canvasSize, sizes) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { onSelect(part, false); returnJob?.cancel(); dragging = true; delta = Offset.Zero },
                                onDragCancel = { delta = Offset.Zero; dragging = false },
                                onDragEnd = {
                                    val result = if (ready) placement.move(part, point.x + delta.x / canvasSize.width, point.y + delta.y / canvasSize.height, sizes) else placement
                                    if (result != placement) { delta = Offset.Zero; dragging = false; onChanged(result) }
                                    else {
                                        val from = delta; dragging = false
                                        returnJob = scope.launch { animate(1f, 0f, animationSpec = tween(180)) { value, _ -> delta = from * value } }
                                    }
                                }
                            ) { change, amount -> change.consume(); delta += amount }
                        },
                    contentAlignment = Alignment.Center
                ) { FreePartContent(part, settings, onSelect) }
            }
        }
    }
}

@Composable private fun FreePartContent(part: FreeWidgetPart, settings: AppSettings, onSelect: (FreeWidgetPart, Boolean) -> Unit) {
    val skin = LocalAppSkin.current
    when (part) {
        FreeWidgetPart.TITLE -> Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("خرج‌یار", color = skin.accent, fontWeight = FontWeight.Bold, fontSize = settings.widgetTitleSize.sp, maxLines = 1)
            Box(Modifier.fillMaxWidth().height(1.dp).background(skin.accent))
        }
        FreeWidgetPart.CLOCK -> Text("۲۰:۵۶", color = skin.bigNumberColor, fontWeight = FontWeight.Bold, fontSize = settings.widgetClockSize.sp, maxLines = 1)
        FreeWidgetPart.DATES -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("یکشنبه ۱۵ آذر", color = skin.onBackdrop, fontSize = settings.widgetDateSize.sp, maxLines = 1, overflow = TextOverflow.Clip)
            Text("22 Sept 2026", color = skin.onBackdrop, fontSize = (settings.widgetDateSize - 1).sp, maxLines = 1)
        }
        FreeWidgetPart.WEATHER -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("تهران  ۲۴°", color = skin.onBackdrop, fontSize = settings.widgetDateSize.sp, maxLines = 1)
            Image(painterResource(R.drawable.weather_sun), null, Modifier.padding(top = 2.dp).size(settings.widgetWeatherIconSize.dp))
        }
        FreeWidgetPart.VALUES, FreeWidgetPart.VALUE2, FreeWidgetPart.VALUE3 -> {
            val first = part == FreeWidgetPart.VALUES
            val third = part == FreeWidgetPart.VALUE3
            val label = when { third -> "مانده حساب"; settings.widgetContent == WidgetContent.RECENT -> if (first) "واریز" else "برداشت"; first && settings.widgetContent == WidgetContent.SUMMARY -> "واریز مهر"; else -> "برداشت مهر" }
            val value = if (settings.widgetShowNumbers && settings.amountsVisible && (!settings.appLockEnabled || settings.widgetShowNumbersWhenLocked)) if (first) "۵٬۸۷۰٬۰۰۰" else "۳٬۲۵۰٬۰۰۰" else "••••"
            val iconSize = max(settings.widgetValueSize, settings.widgetLabelSize) * LocalDensity.current.fontScale
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size((iconSize * 1.5f).dp).clip(CircleShape).background(skin.onBackdrop.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                        Icon(painterResource(if (third) R.drawable.w_ic_wallet else if (first && settings.widgetContent != WidgetContent.TODAY_EXPENSE && settings.widgetContent != WidgetContent.MONTH_EXPENSE) R.drawable.w_ic_up else R.drawable.w_ic_down), null,
                            tint = if (third) skin.accent else if (first && settings.widgetContent != WidgetContent.TODAY_EXPENSE && settings.widgetContent != WidgetContent.MONTH_EXPENSE) skin.incomeColor else skin.expenseColor,
                            modifier = Modifier.size(iconSize.dp))
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(label, modifier = Modifier.clickable { onSelect(part, true) }, color = skin.onBackdrop, fontSize = settings.widgetLabelSize.sp, maxLines = 1)
                    Spacer(Modifier.width(4.dp))
                    Text(value, modifier = Modifier.pointerInput(part) {
                            // Observe the touch without consuming it: long-press dragging and scrolling
                            // must remain available, and child labels can refine the selection on tap.
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onSelect(part, false)
                                waitForUpOrCancellation()
                            }
                        }, color = skin.bigNumberColor, fontSize = settings.widgetValueSize.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
        }
        FreeWidgetPart.REFRESH -> Icon(Icons.Filled.Refresh, contentDescription = "بروزرسانی", tint = skin.accent, modifier = Modifier.size(28.dp))
    }
}
