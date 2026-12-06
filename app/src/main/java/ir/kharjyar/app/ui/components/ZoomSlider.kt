package ir.kharjyar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.kharjyar.app.ui.theme.LocalAppSkin

/** Glass-style size control. Material's slider still handles touch, keyboard and accessibility. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ZoomSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    compact: Boolean = false,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val skin = LocalAppSkin.current
    val dark = skin.dark
    val background = if (dark) listOf(Color(0xFF4B5669), Color(0xFF2E3A50))
        else listOf(Color(0xFFE9EDF4), Color(0xFFD3DCE9))
    val ink = if (dark) Color(0xFFF6F8FC) else Color(0xFF334156)
    val line = if (dark) Color.White else Color(0xFF526680)
    val bubble = if (dark) listOf(Color(0xFF8995A8), Color(0xFF56647B))
        else listOf(Color(0xFFF6F8FC), Color(0xFFCCD6E4))

    // The reference grows from the small A on the physical left to the large A on
    // the right, including in Persian RTL screens. Material also uses this direction.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = modifier.fillMaxWidth()
                .clip(RoundedCornerShape(if (compact) 16.dp else 22.dp))
                .background(Brush.linearGradient(background))
                .border(1.dp, ink.copy(alpha = .32f), RoundedCornerShape(if (compact) 16.dp else 22.dp))
                .padding(horizontal = if (compact) 10.dp else 16.dp)
                .padding(top = if (compact) 28.dp else 34.dp, bottom = if (compact) 4.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 12.dp)
        ) {
            Text("A", modifier = Modifier.clearAndSetSemantics {}, fontSize = 16.sp,
                fontWeight = FontWeight.Bold, color = ink.copy(alpha = .65f))
            Slider(
                value = value.coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                onValueChangeFinished = onValueChangeFinished,
                modifier = Modifier.weight(1f).height(48.dp)
                    .testTag("zoom-slider")
                    .semantics { contentDescription = accessibilityLabel; stateDescription = valueLabel },
                thumb = {
                    Box(Modifier.size(if (compact) 20.dp else 24.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(if (compact) 20.dp else 24.dp)
                            .shadow(6.dp, CircleShape)
                            .background(if (dark) Color(0xFF778395) else Color(0xFFD8E0EC), CircleShape)
                            .border(2.dp, ink, CircleShape))
                        Column(
                            modifier = Modifier.requiredWidth(if (compact) 52.dp else 60.dp).offset(y = (-27).dp).wrapContentHeight(unbounded = true),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(valueLabel, modifier = Modifier.fillMaxWidth()
                                .shadow(5.dp, RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(bubble), RoundedCornerShape(14.dp))
                                .border(.7.dp, ink.copy(alpha = .55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 3.dp, vertical = 2.dp)
                                .clearAndSetSemantics {},
                                textAlign = TextAlign.Center, maxLines = 1,
                                fontSize = 11.sp, fontWeight = FontWeight.Bold, color = ink)
                            Canvas(Modifier.size(width = 10.dp, height = 5.dp)) {
                                val pointer = Path().apply { moveTo(0f, 0f); lineTo(size.width, 0f); lineTo(size.width / 2f, size.height); close() }
                                drawPath(pointer, bubble.last())
                                drawPath(pointer, ink.copy(alpha = .5f), style = Stroke(.7.dp.toPx()))
                            }
                        }
                    }
                },
                track = { state ->
                    val fraction = ((state.value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
                    Canvas(Modifier.fillMaxWidth().height(16.dp)) {
                        val y = size.height / 2f
                        val stroke = 3.dp.toPx()
                        drawLine(line.copy(alpha = .18f), Offset(0f, y), Offset(size.width, y), stroke, cap = StrokeCap.Round)
                        if (fraction > 0f) {
                            val end = Offset(size.width * fraction, y)
                            drawLine(line.copy(alpha = .10f), Offset(0f, y), end, 9.dp.toPx(), cap = StrokeCap.Round)
                            drawLine(line.copy(alpha = .88f), Offset(0f, y), end, stroke, cap = StrokeCap.Round)
                        }
                    }
                }
            )
            Text("A", modifier = Modifier.clearAndSetSemantics {}, fontSize = 27.sp,
                fontWeight = FontWeight.Bold, color = ink)
        }
    }
}
