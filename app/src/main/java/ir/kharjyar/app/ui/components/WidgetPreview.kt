package ir.kharjyar.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import ir.kharjyar.app.R
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kharjyar.app.core.date.PersianDate
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.prefs.WidgetLayout
import ir.kharjyar.app.data.prefs.WidgetAlign
import ir.kharjyar.app.data.prefs.WidgetVAlign
import kotlin.math.roundToInt
import ir.kharjyar.app.ui.theme.LocalAppSkin

/** یک ردیف پیش‌نمایش ویجت؛ `income` جهت آیکون را مشخص می‌کند (null یعنی بدون جهت). */
data class WidgetPreviewLine(val label: String, val value: String, val income: Boolean? = null)

/**
 * پیش‌نمایش ویجت داخل «تنظیمات ویجت».
 * پشت کارت یک نوار رنگی کشیده می‌شود تا اثر شیشه‌ای بودن واقعاً دیده شود.
 * همه گزینه‌های اختیاری (عنوان، ساعت، تاریخ‌ها و اندازه فونت‌ها) در پیش‌نمایش
 * هم اعمال می‌شوند تا کاربر نتیجه را پیش از اعمال روی ویجت واقعی ببیند.
 */
@Composable
fun WidgetPreview(
    layout: WidgetLayout,
    opacity: Int,
    showNumbers: Boolean,
    lines: List<WidgetPreviewLine>,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    showClock: Boolean = true,
    showDates: Boolean = true,
    weatherIconSize: Int = 24,
    clockSize: Int = 30,
    valueSize: Int = 12,
    labelSize: Int = 10,
    editable: Boolean = false,
    titleAlign: WidgetAlign = WidgetAlign.START,
    titleVAlign: WidgetVAlign = WidgetVAlign.TOP,
    clockAlign: WidgetAlign = WidgetAlign.END,
    clockVAlign: WidgetVAlign = WidgetVAlign.TOP,
    valuesAlign: WidgetAlign = WidgetAlign.START,
    valuesVAlign: WidgetVAlign = WidgetVAlign.CENTER,
    onTitlePlaced: ((WidgetAlign, WidgetVAlign) -> Unit)? = null,
    onValuesPlaced: ((WidgetAlign, WidgetVAlign) -> Unit)? = null,
    onClockPlaced: ((WidgetAlign, WidgetVAlign) -> Unit)? = null
) {
    val skin = LocalAppSkin.current
    val today = PersianDate.today()
    val jalali = "${today.dayOfWeekName()} ${Digits.toPersian(today.day.toString())} ${today.monthName()}"
    val opts = PreviewOptions(showTitle, showClock, showDates, clockSize, valueSize, labelSize, weatherIconSize)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            // شبیه‌سازی تصویر زمینه گوشی
            .background(
                Brush.linearGradient(
                    listOf(skin.heroGradient.first(), skin.heroGradient.last(), skin.accent)
                )
            )
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(skin.cardColor.copy(alpha = opacity / 100f))
                .border(1.dp, skin.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(12.dp)
        ) {
            when (layout) {
                WidgetLayout.PANELS, WidgetLayout.STACKED ->
                    PanelsPreview(jalali, lines, showNumbers, opts)
                WidgetLayout.ROYAL ->
                    RoyalPreview(jalali, lines, showNumbers, opts)
                else ->
                    SplitPreview(layout, jalali, lines, showNumbers, opts)
            }
            if (editable) {
                PlacementGrid(skin.onBackdrop.copy(alpha=.18f))
                DraggablePreviewElement("خرج‌یار و خط", titleAlign, titleVAlign, skin.accent, onTitlePlaced)
                DraggablePreviewElement("قیمت‌ها", valuesAlign, valuesVAlign, skin.expenseColor, onValuesPlaced)
                DraggablePreviewElement("ساعت و تاریخ", clockAlign, clockVAlign, skin.incomeColor, onClockPlaced)
            }
        }
    }
}

/** گزینه‌های نمایشی مشترک بین قالب‌های پیش‌نمایش. */
private data class PreviewOptions(
    val showTitle: Boolean,
    val showClock: Boolean,
    val showDates: Boolean,
    val clockSize: Int,
    val valueSize: Int,
    val labelSize: Int,
    val weatherIconSize: Int
)

/** دوبخشی و مینیمال: مقادیر راست، ساعت چپ. */
@Composable
private fun SplitPreview(
    layout: WidgetLayout,
    jalali: String,
    lines: List<WidgetPreviewLine>,
    showNumbers: Boolean,
    opts: PreviewOptions
) {
    val skin = LocalAppSkin.current
    val big = layout == WidgetLayout.MINIMAL
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            if (opts.showTitle) {
                Text(
                    "خرج‌یار",
                    fontSize = if (big) 20.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = skin.accent
                )
                Spacer(Modifier.height(if (big) 5.dp else 2.dp))
                Box(
                    Modifier
                        .width(44.dp)
                        .height(1.dp)
                        .background(skin.onBackdrop.copy(alpha = 0.25f))
                )
                Spacer(Modifier.height(8.dp))
            }
            lines.forEach { ValueRow(it, showNumbers, opts) }
        }
        if (layout != WidgetLayout.MINIMAL) {
            Box(
                Modifier
                    .width(1.dp)
                    .height(64.dp)
                    .background(skin.onBackdrop.copy(alpha = 0.2f))
            )
        }
        Spacer(Modifier.width(12.dp))
        ClockBlock(jalali, opts, big)
    }
}

/** نواری: سربرگ بالا، مقادیر در نوارهای جدا. */
@Composable
private fun PanelsPreview(
    jalali: String,
    lines: List<WidgetPreviewLine>,
    showNumbers: Boolean,
    opts: PreviewOptions
) {
    val skin = LocalAppSkin.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (opts.showTitle) {
                Icon(
                    Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = skin.accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "خرج‌یار",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = skin.accent
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(Modifier.width(44.dp).height(1.dp).background(skin.accent.copy(alpha=.42f)))
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            ClockBlock(jalali, opts, false)
        }
        Spacer(Modifier.height(8.dp))
        lines.forEach { line ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 5.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(skin.onBackdrop.copy(alpha = 0.10f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ValueRow(line, showNumbers, opts)
            }
        }
    }
}

/** لوکس: ساعت خیلی بزرگ بالا، مقادیر با خط جداکننده. */
@Composable
private fun RoyalPreview(
    jalali: String,
    lines: List<WidgetPreviewLine>,
    showNumbers: Boolean,
    opts: PreviewOptions
) {
    val skin = LocalAppSkin.current
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (opts.showTitle) {
                    Icon(
                        Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = skin.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("خرج‌یار", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = skin.accent)
                }
            }
            ClockBlock(jalali, opts, true)
        }
        Spacer(Modifier.height(9.dp))
        lines.forEachIndexed { i, line ->
            if (i > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(skin.accent.copy(alpha = 0.18f))
                )
                Spacer(Modifier.height(6.dp))
            }
            ValueRow(line, showNumbers, opts)
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** بلوک ساعت و تاریخ‌ها. */
@Composable
private fun ClockBlock(jalali: String, opts: PreviewOptions, big: Boolean) {
    val skin = LocalAppSkin.current
    if (!opts.showClock && !opts.showDates) return
    // اندازه ساعت پیش‌نمایش نسبت به ویجت واقعی کوچک‌تر است تا در کادر جا شود
    val size = (opts.clockSize * if (big) 0.8f else 0.7f).toInt().coerceIn(12, 46)
    Column(horizontalAlignment = Alignment.End) {
        if (opts.showClock) {
            Text(
                Digits.toPersian("20:56"),
                fontSize = size.sp,
                fontWeight = FontWeight.Bold,
                color = skin.bigNumberColor
            )
        }
        if (opts.showDates) {
            Text(jalali, fontSize = 10.sp, color = skin.onBackdrop)
            Text(
                "22 Sept 2026",
                fontSize = 9.sp,
                color = skin.onBackdrop.copy(alpha = 0.7f)
            )
            Image(painterResource(R.drawable.weather_sun), contentDescription = null, modifier = Modifier.padding(top = 2.dp).size(opts.weatherIconSize.coerceIn(12, 48).dp))
        }
    }
}

/** یک ردیف برچسب/مقدار با آیکون جهت همان ردیف. */
@Composable
private fun ValueRow(line: WidgetPreviewLine, showNumbers: Boolean, opts: PreviewOptions) {
    val skin = LocalAppSkin.current
    val income = line.income
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(skin.onBackdrop.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                when (income) {
                    true -> Icons.Filled.CallReceived
                    false -> Icons.Filled.CallMade
                    null -> Icons.Filled.AccountBalanceWallet
                },
                contentDescription = null,
                tint = when (income) {
                    true -> skin.incomeColor
                    false -> skin.expenseColor
                    null -> skin.accent
                },
                modifier = Modifier.size(12.dp)
            )
        }
        Spacer(Modifier.width(7.dp))
        Text(
            line.label,
            fontSize = opts.labelSize.sp,
            color = skin.onBackdrop,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        Text(
            if (showNumbers) line.value else "••••",
            fontSize = opts.valueSize.sp,
            fontWeight = FontWeight.Bold,
            color = skin.bigNumberColor,
            maxLines = 1
        )
    }
}

/** اسلایدر باریک با نمایش مقدار در کپسول رنگ تم. */
@Composable
fun LabeledSlider(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit,
    valueSuffix: String = "",
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val skin = LocalAppSkin.current
    Column(modifier = modifier.fillMaxWidth().padding(vertical = if (compact) 0.dp else 2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = skin.onBackdrop)
            Text(
                Digits.toPersian(value.toString()) + valueSuffix,
                style = MaterialTheme.typography.labelSmall,
                color = skin.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(skin.accent.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            modifier = Modifier.fillMaxWidth().height(if (compact) 22.dp else 28.dp)
                .graphicsLayer { if (compact) scaleY = .55f },
            colors = SliderDefaults.colors(
                thumbColor = skin.accent,
                activeTrackColor = skin.accent,
                inactiveTrackColor = skin.onBackdrop.copy(alpha = 0.16f)
            )
        )
    }
}

private fun placementAlignment(h:WidgetAlign,v:WidgetVAlign)=when(v){
 WidgetVAlign.TOP->when(h){WidgetAlign.START->Alignment.TopStart;WidgetAlign.CENTER->Alignment.TopCenter;WidgetAlign.END->Alignment.TopEnd}
 WidgetVAlign.CENTER->when(h){WidgetAlign.START->Alignment.CenterStart;WidgetAlign.CENTER->Alignment.Center;WidgetAlign.END->Alignment.CenterEnd}
 WidgetVAlign.BOTTOM->when(h){WidgetAlign.START->Alignment.BottomStart;WidgetAlign.CENTER->Alignment.BottomCenter;WidgetAlign.END->Alignment.BottomEnd}
}

@Composable private fun BoxScope.PlacementGrid(color:Color){
 WidgetVAlign.entries.forEach{v->WidgetAlign.entries.forEach{h->
  Box(Modifier.align(placementAlignment(h,v)).size(8.dp).clip(CircleShape).background(color).border(1.dp,Color.White.copy(.16f),CircleShape))
 }}
}

@Composable private fun BoxScope.DraggablePreviewElement(label:String,h:WidgetAlign,v:WidgetVAlign,color:Color,onPlaced:((WidgetAlign,WidgetVAlign)->Unit)?) {
 var dx by remember(h,v){mutableStateOf(0f)};var dy by remember(h,v){mutableStateOf(0f)}
 val rtl=LocalLayoutDirection.current==LayoutDirection.Rtl
 fun horizontalTarget():WidgetAlign{
  val current=WidgetAlign.entries.indexOf(h)
  val physicalStep=when{dx>32f->1;dx< -32f->-1;else->0}
  val logicalStep=if(rtl)-physicalStep else physicalStep
  return WidgetAlign.entries[(current+logicalStep).coerceIn(0,2)]
 }
 fun verticalTarget():WidgetVAlign{
  val current=WidgetVAlign.entries.indexOf(v);val step=when{dy>24f->1;dy< -24f->-1;else->0}
  return WidgetVAlign.entries[(current+step).coerceIn(0,2)]
 }
 Text(label,color=Color.White,fontSize=9.sp,fontWeight=FontWeight.Bold,modifier=Modifier.align(placementAlignment(h,v)).offset{IntOffset(dx.roundToInt(),dy.roundToInt())}.clip(RoundedCornerShape(9.dp)).background(color.copy(alpha=.92f)).border(1.dp,Color.White.copy(.46f),RoundedCornerShape(9.dp)).padding(horizontal=7.dp,vertical=5.dp).pointerInput(h,v){detectDragGestures(onDragEnd={onPlaced?.invoke(horizontalTarget(),verticalTarget());dx=0f;dy=0f},onDragCancel={dx=0f;dy=0f}){change,drag->change.consume();dx+=drag.x;dy+=drag.y}})
}
