package com.vic.note.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun ReminderPickerDialog(
    currentReminderMillis: Long?,
    onSetReminder: (Long) -> Unit,
    onClearReminder: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    val context = LocalContext.current
    val fmt = SimpleDateFormat("MM月dd日 HH:mm", Locale.getDefault())

    fun pickCustomDateTime() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val chosen = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        if (chosen.timeInMillis > System.currentTimeMillis()) {
                            onSetReminder(chosen.timeInMillis)
                        } else {
                            onSetReminder(System.currentTimeMillis() + 60_000L)
                        }
                        onDismiss()
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    true
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Alarm, contentDescription = null, tint = palette.gokuOrange)
                Spacer(Modifier.width(8.dp))
                Text("设置胶囊闹钟提醒", fontWeight = FontWeight.Black)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (currentReminderMillis != null) {
                    Text(
                        text = "当前已设提醒：${fmt.format(Date(currentReminderMillis))}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.gokuOrange
                    )
                }

                val now = System.currentTimeMillis()
                val presets = listOf(
                    "10 分钟后提醒" to (now + 10 * 60_000L),
                    "1 小时后提醒" to (now + 60 * 60_000L),
                    "今晚 20:00" to Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 20); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                        if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1)
                    }.timeInMillis,
                    "明天早上 09:00" to Calendar.getInstance().apply {
                        add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
                    }.timeInMillis
                )

                presets.forEach { (label, ts) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.paperBackground,
                        border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSetReminder(ts)
                                onDismiss()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Text(fmt.format(Date(ts)), fontSize = 11.sp, color = palette.mutedText)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.gokuOrange.copy(alpha = 0.16f),
                    border = BorderStroke(1.3.dp, palette.gokuOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickCustomDateTime() }
                ) {
                    Text(
                        text = "📅 自定义精确日期与时间...",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = palette.gokuOrange,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }

                if (currentReminderMillis != null) {
                    Spacer(Modifier.height(2.dp))
                    TextButton(onClick = {
                        onClearReminder()
                        onDismiss()
                    }) {
                        Text("取消当前提醒", color = palette.starRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
