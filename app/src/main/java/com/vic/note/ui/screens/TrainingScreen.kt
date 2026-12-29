package com.vic.note.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vic.note.data.NoteTemplateType
import com.vic.note.model.BlockType
import com.vic.note.ui.VicNoteUiState
import com.vic.note.ui.components.CapsulePill
import com.vic.note.ui.components.CleanCapsuleCard
import com.vic.note.ui.components.DragonBallBadge
import com.vic.note.ui.components.MangaCard
import com.vic.note.ui.theme.LocalDragonPalette
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Tab 3: Hyperbolic Time Chamber Training & Review Screen.
 * Scouter Power Level + 28-Day Heatmap + Daily Training Journal + Random Review + Templates.
 */
@Composable
fun TrainingScreen(
    state: VicNoteUiState,
    onOpenTodayDaily: () -> Unit,
    onOpenNote: (String) -> Unit,
    onRerollRandom: () -> Unit,
    onCreateFromTemplate: (NoteTemplateType) -> Unit
) {
    val palette = LocalDragonPalette.current
    val activeDays = remember(state.activityHeatmap) { state.activityHeatmap.count { it.count > 0 } }
    val sevenStarCount = remember(state.notes) { state.activeNotes.count { it.starCount == 7 } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = palette.gokuOrange, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text("精神时光屋 · 修炼", fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text("战斗力成长 · 每日打卡 · 随机反刍", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.dragonGold)
            }
        }

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 104.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Saiyan Scouter Power Level & 28-Day Heatmap
            item(key = "scouter") {
                MangaCard(
                    borderColor = palette.gokuOrange,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SCOUTER · 当前笔记战斗力",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = palette.radarGreen,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${state.powerLevel}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = palette.gokuOrange
                            )
                            if (state.powerLevel > 9000) {
                                Text("⚡ IT'S OVER 9000! 超级赛亚人觉醒！", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = palette.dragonGold)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            CapsulePill("共 ${state.activeNotes.size} 颗胶囊", palette.kameBlue)
                            Spacer(Modifier.height(6.dp))
                            CapsulePill("七星神龙 ×$sevenStarCount", palette.starRed)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "近 28 天修炼热力（已活跃 $activeDays 天）",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.mutedText
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        state.activityHeatmap.forEach { day ->
                            val cellColor = when {
                                day.count == 0 -> palette.mutedText.copy(alpha = if (palette.isDark) 0.18f else 0.14f)
                                day.count == 1 -> palette.radarGreen.copy(alpha = 0.72f)
                                day.count == 2 -> palette.dragonGold
                                else -> palette.gokuOrange
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(cellColor)
                                    .border(0.5.dp, palette.inkBorder.copy(alpha = 0.15f), RoundedCornerShape(3.dp))
                            )
                        }
                    }
                }
            }

            // 1.5 Easy Notes Interactive Dragon Ball Monthly Calendar
            item(key = "calendar_view") {
                DragonCalendarCard(
                    state = state,
                    onOpenNote = onOpenNote
                )
            }

            // 2. Daily Training Journal CTA Card
            item(key = "daily_cta") {
                MangaCard(
                    onClick = onOpenTodayDaily,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.gokuOrange,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = Color.White)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("开启今日修炼日记", fontWeight = FontWeight.Black, fontSize = 16.sp)
                            Text("一键直达今天的日记、今日目标清单与每日复盘", fontSize = 12.sp, color = palette.mutedText)
                        }
                        Text("进入 →", fontWeight = FontWeight.ExtraBold, color = palette.gokuOrange, fontSize = 13.sp)
                    }
                }
            }

            // 3. Random Memory Review Card
            item(key = "random_review") {
                val sample = state.randomReviewNote
                MangaCard(
                    onClick = { sample?.let { onOpenNote(it.id) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, tint = palette.radarGreen, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("精神时光屋 · 随机回顾", fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = onRerollRandom) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(3.dp))
                            Text("换一颗", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }

                    if (sample == null) {
                        Text("还没有可回顾的旧胶囊", fontSize = 13.sp, color = palette.mutedText)
                    } else {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DragonBallBadge(stars = sample.starCount, size = 28.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = sample.title.ifBlank { "未命名胶囊" },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val snippet = if (sample.locked) {
                            "🔒 隐私加密胶囊，点击输入 4 位密码解锁回顾"
                        } else {
                            sample.blocks.firstOrNull {
                                (it.type == BlockType.TEXT || it.type == BlockType.CALLOUT) && it.text.isNotBlank()
                            }?.text ?: "点击进入重温这颗胶囊..."
                        }
                        Text(
                            text = snippet,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // 4. Pro Templates Library
            item(key = "templates") {
                MangaCard(modifier = Modifier.fillMaxWidth()) {
                    Text("万能胶囊模板库", fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoteTemplateType.entries.forEach { tpl ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.paperBackground.copy(alpha = if (palette.isDark) 0.55f else 0.72f),
                                border = BorderStroke(1.2.dp, palette.inkBorder.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCreateFromTemplate(tpl) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    DragonBallBadge(stars = tpl.defaultStars, size = 28.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tpl.label, fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                                        Text(tpl.subtitle, fontSize = 11.sp, color = palette.mutedText)
                                    }
                                    Text("使用", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = palette.gokuOrange)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DragonCalendarCard(
    state: VicNoteUiState,
    onOpenNote: (String) -> Unit
) {
    val palette = LocalDragonPalette.current
    val dayFmt = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val todayKey = remember { dayFmt.format(Date()) }

    var monthOffset by remember { mutableIntStateOf(0) }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    val notesByDay = remember(state.notes) {
        val map = HashMap<String, MutableList<com.vic.note.model.CapsuleNote>>()
        state.activeNotes.forEach { n ->
            val k = dayFmt.format(Date(n.updatedAt))
            map.getOrPut(k) { mutableListOf() }.add(n)
            n.reminderAtMillis?.let { rem ->
                val rk = dayFmt.format(Date(rem))
                if (rk != k) map.getOrPut(rk) { mutableListOf() }.add(n)
            }
        }
        map
    }

    val monthCal = remember(monthOffset) {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, monthOffset)
        }
    }
    val year = monthCal.get(Calendar.YEAR)
    val month = monthCal.get(Calendar.MONTH) + 1
    val firstWeekdayOffset = monthCal.get(Calendar.DAY_OF_WEEK) - 1 // Sunday=0
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)

    val dayCells = remember(year, month) {
        val list = ArrayList<Pair<Int, String>?>()
        repeat(firstWeekdayOffset) { list.add(null) }
        for (d in 1..daysInMonth) {
            val key = String.format(Locale.US, "%04d-%02d-%02d", year, month, d)
            list.add(d to key)
        }
        while (list.size % 7 != 0) list.add(null)
        list
    }

    MangaCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("📅 龙珠月历 · ${year}年${month}月", fontWeight = FontWeight.Black, fontSize = 15.sp, modifier = Modifier.weight(1f))
            IconButton(onClick = { monthOffset-- }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "上个月")
            }
            IconButton(onClick = { monthOffset++ }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "下个月")
            }
        }

        Spacer(Modifier.height(6.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("日", "一", "二", "三", "四", "五", "六").forEach { w ->
                Text(
                    text = w,
                    textAlign = TextAlign.Center,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.mutedText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        dayCells.chunked(7).forEach { week ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                week.forEach { cell ->
                    if (cell == null) {
                        Spacer(Modifier.weight(1f))
                    } else {
                        val (dayNum, key) = cell
                        val hasNotes = !notesByDay[key].isNullOrEmpty()
                        val isSelected = selectedDayKey == key
                        val isToday = todayKey == key
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> palette.gokuOrange
                                        isToday -> palette.gokuOrange.copy(alpha = 0.18f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { selectedDayKey = key }
                                .padding(vertical = 5.dp)
                        ) {
                            Text(
                                text = "$dayNum",
                                fontSize = 12.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(
                                        when {
                                            hasNotes && isSelected -> Color.White
                                            hasNotes -> palette.dragonGold
                                            else -> Color.Transparent
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }

        val dayNotes = notesByDay[selectedDayKey].orEmpty()
        Spacer(Modifier.height(10.dp))
        Text(
            text = "$selectedDayKey 的胶囊笔记（${dayNotes.size} 篇）：",
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = palette.gokuOrange
        )
        if (dayNotes.isEmpty()) {
            Text("这一天暂无记录，点右下角 + 写一条吧", fontSize = 11.5.sp, color = palette.mutedText, modifier = Modifier.padding(top = 4.dp))
        } else {
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                dayNotes.forEach { n ->
                    CleanCapsuleCard(
                        note = n,
                        isMasonry = false,
                        onClick = { onOpenNote(n.id) },
                        onLongClick = { onOpenNote(n.id) }
                    )
                }
            }
        }
    }
}
