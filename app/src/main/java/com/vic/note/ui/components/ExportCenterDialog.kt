package com.vic.note.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.data.ExportFormat
import com.vic.note.model.CapsuleNote
import com.vic.note.ui.theme.LocalDragonPalette

@Composable
fun ExportCenterDialog(
    note: CapsuleNote,
    suggestedFileName: (ExportFormat) -> String,
    onExportShare: (ExportFormat) -> Unit,
    onExportSaveToUri: (ExportFormat, Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalDragonPalette.current
    var pendingSaveFormat by remember { mutableStateOf<ExportFormat?>(null) }

    val createPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType)) { uri ->
        if (uri != null) onExportSaveToUri(ExportFormat.PDF, uri)
    }
    val createMdLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.MARKDOWN.mimeType)) { uri ->
        if (uri != null) onExportSaveToUri(ExportFormat.MARKDOWN, uri)
    }
    val createHtmlLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.HTML.mimeType)) { uri ->
        if (uri != null) onExportSaveToUri(ExportFormat.HTML, uri)
    }
    val createTxtLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.TXT.mimeType)) { uri ->
        if (uri != null) onExportSaveToUri(ExportFormat.TXT, uri)
    }
    val createZipLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(ExportFormat.ZIP.mimeType)) { uri ->
        if (uri != null) onExportSaveToUri(ExportFormat.ZIP, uri)
    }

    fun launchSavePicker(format: ExportFormat) {
        pendingSaveFormat = format
        val name = suggestedFileName(format)
        when (format) {
            ExportFormat.PDF -> createPdfLauncher.launch(name)
            ExportFormat.MARKDOWN -> createMdLauncher.launch(name)
            ExportFormat.HTML -> createHtmlLauncher.launch(name)
            ExportFormat.TXT -> createTxtLauncher.launch(name)
            ExportFormat.ZIP -> createZipLauncher.launch(name)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = palette.gokuOrange)
                Spacer(Modifier.width(8.dp))
                Text("胶囊多格式导出中心", fontWeight = FontWeight.Black)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "支持直接另存到手机任意文件夹（如 Download/）或一键分享给微信/WPS：",
                    fontSize = 11.5.sp,
                    color = palette.mutedText
                )
                ExportFormat.entries.forEach { format ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.cardSurface,
                        border = BorderStroke(
                            1.3.dp,
                            if (format == ExportFormat.PDF) palette.gokuOrange else palette.inkBorder.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = format.label,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = if (format == ExportFormat.PDF) palette.gokuOrange else MaterialTheme.colorScheme.onSurface
                            )
                            Text(format.subtitle, fontSize = 11.sp, color = palette.mutedText)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = { launchSavePicker(format) }) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("存到手机", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                TextButton(onClick = {
                                    onDismiss()
                                    onExportShare(format)
                                }) {
                                    Icon(Icons.Default.IosShare, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("直接分享", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
