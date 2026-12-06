package ir.kharjyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ir.kharjyar.app.ui.theme.LocalAppSkin

internal data class VoiceResultRow(val label:String, val value:String, val detail:String="", val highlighted:Boolean=false)
internal data class VoiceResultContent(val title:String,val message:String="",val rows:List<VoiceResultRow> = emptyList(),val footnote:String="",val loading:Boolean=false)

/** Same width, shape and theme colors as the voice capture panel; content scrolls on small screens. */
@Composable internal fun VoiceResultDialog(content:VoiceResultContent, notice:String?, onDismiss:()->Unit) {
    val skin=LocalAppSkin.current
    val shape=RoundedCornerShape(30.dp)
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)) {
        Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).heightIn(max=520.dp)
            .background(Brush.linearGradient(listOf(skin.dialogColor,skin.cardColor)),shape)
            .border(2.dp,Brush.linearGradient(listOf(skin.accent,skin.heroGradient.last())),shape)
            .verticalScroll(rememberScrollState()).padding(horizontal=20.dp,vertical=20.dp),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.SpaceBetween) {
                Text(content.title,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge,fontWeight=FontWeight.Bold,color=skin.onBackdrop)
                TextButton(onClick=onDismiss){Text("بستن",color=skin.accent)}
            }
            if(content.loading) Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                CircularProgressIndicator(Modifier.size(22.dp),strokeWidth=2.dp,color=skin.accent)
                Text("در حال دریافت اطلاعات…",color=skin.onBackdrop,style=MaterialTheme.typography.bodyMedium)
            }
            if(content.message.isNotBlank()) Text(content.message,color=skin.onBackdrop,style=MaterialTheme.typography.bodyMedium)
            content.rows.forEach { row ->
                Column(Modifier.fillMaxWidth().background(skin.accent.copy(alpha=if(row.highlighted) .15f else .06f),RoundedCornerShape(16.dp))
                    .border(1.dp,skin.accent.copy(alpha=if(row.highlighted) .55f else .17f),RoundedCornerShape(16.dp)).padding(13.dp),
                    verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Text(row.label,color=skin.onBackdrop,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.Medium)
                    Text(row.value,color=if(row.highlighted)skin.bigNumberColor else skin.onBackdrop,
                        style=if(row.highlighted)MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold)
                    if(row.detail.isNotBlank()) Text(row.detail,color=skin.onBackdrop.copy(alpha=.8f),style=MaterialTheme.typography.bodySmall)
                }
            }
            if(content.footnote.isNotBlank())Text(content.footnote,color=skin.onBackdrop.copy(alpha=.78f),style=MaterialTheme.typography.bodySmall)
            if(!notice.isNullOrBlank())Text(notice,color=skin.onBackdrop.copy(alpha=.78f),style=MaterialTheme.typography.bodySmall)
        }
    }
}
