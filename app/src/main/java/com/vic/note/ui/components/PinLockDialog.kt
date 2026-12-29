package com.vic.note.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.ui.theme.LocalDragonPalette

enum class PinDialogMode {
    SETUP_NEW,
    VERIFY_EXISTING,
    CHANGE_PIN
}

@Composable
fun PinLockDialog(
    mode: PinDialogMode,
    subtitle: String,
    errorText: String?,
    onSubmitPin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    var entered by remember(mode) { mutableStateOf("") }
    var firstStepPin by remember(mode) { mutableStateOf<String?>(null) }
    var localError by remember(mode, errorText) { mutableStateOf(errorText) }

    fun onDigit(d: String) {
        if (entered.length >= 4) return
        localError = null
        val next = entered + d
        entered = next
        if (next.length == 4) {
            if (mode == PinDialogMode.SETUP_NEW) {
                if (firstStepPin == null) {
                    firstStepPin = next
                    entered = ""
                } else if (firstStepPin == next) {
                    onSubmitPin(next)
                } else {
                    localError = "两次输入的 4 位密码不一致，请重设"
                    firstStepPin = null
                    entered = ""
                }
            } else {
                onSubmitPin(next)
                entered = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = palette.gokuOrange)
                Text(
                    text = when {
                        mode == PinDialogMode.SETUP_NEW && firstStepPin == null -> "设置 4 位胶囊密码"
                        mode == PinDialogMode.SETUP_NEW -> "再次输入确认密码"
                        mode == PinDialogMode.CHANGE_PIN -> "验证当前密码以修改"
                        else -> "输入 4 位密码解锁"
                    },
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp
                )
            }
        },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(subtitle, fontSize = 12.sp, color = palette.mutedText)
                Spacer(Modifier.height(14.dp))

                // 4 Dragon Ball PIN Dots
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (i in 0 until 4) {
                        val filled = i < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(if (filled) palette.gokuOrange else Color.Transparent)
                                .border(2.dp, if (filled) palette.gokuOrange else palette.mutedText, CircleShape)
                        )
                    }
                }

                if (!localError.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(localError!!, color = palette.starRed, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.height(16.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("C", "0", "DEL")
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            row.forEach { key ->
                                Surface(
                                    shape = CircleShape,
                                    color = palette.paperBackground,
                                    border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clickable {
                                            when (key) {
                                                "C" -> entered = ""
                                                "DEL" -> if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                                else -> onDigit(key)
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (key == "DEL") {
                                            Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "退格", modifier = Modifier.size(20.dp))
                                        } else {
                                            Text(
                                                text = key,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}
