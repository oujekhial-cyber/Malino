package ir.kharjyar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ir.kharjyar.app.ui.theme.LocalAppSkin

data class SummaryMetric(val label:String,val value:String,val color:Color,val icon:ImageVector)

/** Same soft, theme-aware page treatment used by the vehicle section. */
@Composable
fun managementPageBackground(): Brush {
    val surface = MaterialTheme.colorScheme.surface
    val accent = MaterialTheme.colorScheme.primary
    return if (LocalAppSkin.current.dark)
        Brush.verticalGradient(listOf(opaqueCardTint(accent, surface, .12f), surface, surface))
    else Brush.verticalGradient(listOf(opaqueCardTint(accent, surface, .10f), surface, opaqueCardTint(accent, surface, .06f)))
}

/** Use the physical direction of back, not a fixed left-pointing icon in an RTL layout. */
internal fun managementBackImage(direction: LayoutDirection): ImageVector =
    if (direction == LayoutDirection.Rtl) Icons.Filled.ArrowForward else Icons.Filled.ArrowBack

@Composable
fun ManagementBackIcon(contentDescription: String? = null, tint: Color = LocalContentColor.current) {
    Icon(managementBackImage(LocalLayoutDirection.current), contentDescription, tint = tint)
}

/** Rounded header and independent metric cards, matching the vehicle detail visual language. */
@Composable
fun ModernSummaryHero(title:String,subtitle:String,accent:Color,metrics:List<SummaryMetric>,icon:ImageVector=Icons.Filled.AutoGraph) {
    val surface = MaterialTheme.colorScheme.surface.copy(alpha=1f)
    val heroTint = accent.copy(alpha = .34f).compositeOver(Color(0xFF142755))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            modifier=Modifier.fillMaxWidth(), shape=RoundedCornerShape(24.dp),
            color=Color(0xFF101D41), shadowElevation=5.dp
        ) {
            Box(Modifier.background(Brush.linearGradient(listOf(Color(0xFF142755), heroTint, Color(0xFF1C2255)))).padding(18.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 78.dp), verticalAlignment=Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).background(Color.White.copy(alpha=.15f),RoundedCornerShape(17.dp)),contentAlignment=Alignment.Center) {
                        Icon(icon,null,tint=Color.White,modifier=Modifier.size(27.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                        Text(title,style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Black,color=Color.White)
                        Text(subtitle,style=MaterialTheme.typography.bodySmall,color=Color.White.copy(alpha=.9f))
                    }
                }
            }
        }
        if (metrics.isNotEmpty()) BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = minOf(metrics.size, if (maxWidth >= 420.dp && LocalDensity.current.fontScale <= 1.1f) 3 else if (maxWidth >= 230.dp) 2 else 1)
            Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                metrics.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                        row.forEach { metric ->
                            Surface(Modifier.weight(1f).fillMaxHeight(),shape=RoundedCornerShape(17.dp),color=surface,
                                border=BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant.copy(alpha=.55f)),shadowElevation=2.dp) {
                                Column(Modifier.fillMaxWidth().padding(horizontal=10.dp,vertical=11.dp),horizontalAlignment=Alignment.CenterHorizontally,
                                    verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(36.dp).background(opaqueCardTint(metric.color, surface, .16f),CircleShape),contentAlignment=Alignment.Center) {
                                        Icon(metric.icon,null,tint=metric.color,modifier=Modifier.size(19.dp))
                                    }
                                    Text(metric.label,style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center)
                                    Text(metric.value,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.onSurface,style=MaterialTheme.typography.bodyMedium,textAlign=TextAlign.Center)
                                }
                            }
                        }
                        // Keep an odd last card aligned with the other rows without narrowing its text.
                        repeat(columns-row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}
