package com.driplab.app.ui.note

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.CoffeeMaker
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiFoodBeverage
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewNote
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteScreen(
    viewModel: NoteViewModel = hiltViewModel(),
    onEditFrenchPressNote: (Long) -> Unit = {},
    onEditVietnameseDripNote: (Long) -> Unit = {},
    onEditMokaPotNote: (Long) -> Unit = {},
    onEditPortableCoffeeNote: (Long) -> Unit = {},
    onEditPourOverNote: (Long) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var detailEntry by remember { mutableStateOf<TimelineEntry?>(null) }
    val rows = buildTimelineRows(
        entries = state.entries,
        now = System.currentTimeMillis(),
        expandedKeys = state.expandedKeys,
        highlightKey = state.highlightKey
    )

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    LaunchedEffect(state.highlightKey) {
        val key = state.highlightKey ?: return@LaunchedEffect
        val index = rows.indexOfFirst { row ->
            row is TimelineRow.NoteRow && row.entry.key == key
        }
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "冲煮笔记",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier.height(40.dp),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = { viewModel.updateSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("搜索配方 / 评价 / 备注", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "清空搜索")
                        }
                    }
                },
                singleLine = true
            )

            if (state.searchQuery.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.matchKeys.isEmpty()) "命中 0 条" else "命中 ${state.matchKeys.size} 条 · 第 ${state.currentMatchIndex + 1} 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Row {
                        IconButton(
                            onClick = { viewModel.previousMatch() },
                            enabled = state.matchKeys.isNotEmpty()
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "上一条")
                        }
                        IconButton(
                            onClick = { viewModel.nextMatch() },
                            enabled = state.matchKeys.isNotEmpty()
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "下一条")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = { viewModel.expandAll() }) { Text("展开全部", fontSize = 12.sp) }
                TextButton(onClick = { viewModel.collapseAll() }) { Text("折叠全部", fontSize = 12.sp) }
            }

            if (state.entries.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无冲煮笔记，开始冲煮后自动记录",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    rows.forEach { row ->
                        item(key = rowKey(row)) {
                            when (row) {
                                is TimelineRow.YearHeader -> YearHeaderRow(
                                    row = row,
                                    onClick = { viewModel.toggleGroup(yearKey(row.year)) }
                                )
                                is TimelineRow.MonthHeader -> MonthHeaderRow(
                                    row = row,
                                    onClick = { viewModel.toggleGroup(monthKey(row.year, row.month)) }
                                )
                                is TimelineRow.TenDayHeader -> TenDayHeaderRow(
                                    row = row,
                                    onClick = { viewModel.toggleGroup(tenDayKey(row.year, row.month, row.period)) }
                                )
                                is TimelineRow.NoteRow -> TimelineNoteCard(
                                    entry = row.entry,
                                    highlighted = row.highlighted,
                                    onOpenDetail = { detailEntry = row.entry },
                                    onEdit = {
                                        when (row.entry.method) {
                                            BrewMethod.FRENCH_PRESS -> onEditFrenchPressNote(row.entry.id)
                                            BrewMethod.VIETNAM_DRIP -> onEditVietnameseDripNote(row.entry.id)
                                            BrewMethod.MOKA_POT -> onEditMokaPotNote(row.entry.id)
                                            BrewMethod.PORTABLE_COFFEE -> onEditPortableCoffeeNote(row.entry.id)
                                            else -> onEditPourOverNote(row.entry.id)
                                        }
                                    },
                                    onDelete = { viewModel.requestDelete(row.entry) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showEditDialog && state.editingNote != null) {
        EditNoteDialog(
            note = state.editingNote!!,
            onSave = { updated -> viewModel.saveEditedNote(updated) },
            onDismiss = { viewModel.dismissEditDialog() }
        )
    }

    state.deleteTarget?.let { target ->
        if (com.driplab.app.core.photo.NotePhotoUtils.parsePhotoPaths(target.photoPath, target.photoPaths).isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDelete() },
                title = { Text("删除笔记") },
                text = { Text("是否同时删除本机照片文件？") },
                confirmButton = {
                    Row {
                        TextButton(onClick = { viewModel.dismissDelete() }) { Text("取消") }
                        TextButton(onClick = { viewModel.confirmDelete(false) }) { Text("仅删笔记") }
                        TextButton(onClick = { viewModel.confirmDelete(true) }) {
                            Text("同时删除照片", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { viewModel.dismissDelete() },
                title = { Text("删除笔记") },
                text = { Text("确定删除这条笔记吗？") },
                confirmButton = {
                    TextButton(onClick = { viewModel.confirmDelete(false) }) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissDelete() }) { Text("取消") }
                }
            )
        }
    }

    detailEntry?.let { entry ->
        NoteDetailDialog(
            entry = entry,
            onDismiss = { detailEntry = null },
            onEdit = {
                detailEntry = null
                when (entry.method) {
                    BrewMethod.FRENCH_PRESS -> onEditFrenchPressNote(entry.id)
                    BrewMethod.VIETNAM_DRIP -> onEditVietnameseDripNote(entry.id)
                    BrewMethod.MOKA_POT -> onEditMokaPotNote(entry.id)
                    BrewMethod.PORTABLE_COFFEE -> onEditPortableCoffeeNote(entry.id)
                    else -> onEditPourOverNote(entry.id)
                }
            }
        )
    }
}

private fun rowKey(row: TimelineRow): String = when (row) {
    is TimelineRow.YearHeader -> "year_${row.year}"
    is TimelineRow.MonthHeader -> "month_${row.year}_${row.month}"
    is TimelineRow.TenDayHeader -> "ten_${row.year}_${row.month}_${row.period}"
    is TimelineRow.NoteRow -> "note_${row.entry.key}"
}

@Composable
private fun YearHeaderRow(row: TimelineRow.YearHeader, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (row.expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "${row.year}年 · ${row.count} 条",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun MonthHeaderRow(row: TimelineRow.MonthHeader, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = if (row.indent) 20.dp else 0.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (row.expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            "${row.year}年${row.month}月 · ${row.count} 条",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TenDayHeaderRow(row: TimelineRow.TenDayHeader, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = if (row.indent) 36.dp else 16.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            if (row.expanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(2.dp))
        Text(
            "${row.month}月${tenDayLabel(row.period)} · ${row.count} 条",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun TimelineNoteCard(
    entry: TimelineEntry,
    highlighted: Boolean,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isFrenchPress = entry.method == BrewMethod.FRENCH_PRESS
    val isVietnamese = entry.method == BrewMethod.VIETNAM_DRIP
    val isMokaPot = entry.method == BrewMethod.MOKA_POT
    val isPortable = entry.method == BrewMethod.PORTABLE_COFFEE
    val badgeColor = when {
        isFrenchPress -> MaterialTheme.colorScheme.tertiary
        isVietnamese -> MaterialTheme.colorScheme.secondary
        isMokaPot -> MaterialTheme.colorScheme.error
        isPortable -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeText = when {
        isFrenchPress -> "法压壶"
        isVietnamese -> "越南滴滤"
        isMokaPot -> "摩卡壶"
        isPortable -> "便携咖啡"
        else -> "手冲"
    }
    val badgeIcon = when {
        isFrenchPress -> Icons.Default.LocalCafe
        isVietnamese -> Icons.Default.EmojiFoodBeverage
        isMokaPot -> Icons.Default.CoffeeMaker
        isPortable -> Icons.Default.Coffee
        else -> Icons.Default.WaterDrop
    }
    val photoPaths = remember(entry.photoPath, entry.photoPaths) {
        com.driplab.app.core.photo.NotePhotoUtils.parsePhotoPaths(entry.photoPath, entry.photoPaths)
    }
    var viewerIndex by remember(entry.key) { mutableStateOf<Int?>(null) }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenDetail),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (highlighted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = if (highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 卡片顶部方式标签与日期
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(badgeColor.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = badgeText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = badgeColor
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatRelativeTime(entry.brewDate, System.currentTimeMillis()),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatAbsoluteDate(entry.brewDate),
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            // 柔和分割线：两端渐隐
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.recipeName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onEdit,
                            modifier = Modifier.height(30.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 1.dp,
                                focusedElevation = 4.dp,
                                hoveredElevation = 4.dp
                            )
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("编辑", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onDelete,
                            modifier = Modifier.height(30.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 4.dp,
                                pressedElevation = 1.dp,
                                focusedElevation = 4.dp,
                                hoveredElevation = 4.dp
                            )
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("删除", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                val beanLine = listOf(
                    entry.beanBrand,
                    entry.beanSpecies,
                    entry.beanRoastLevel,
                    entry.beanProcessMethod
                ).filter { it.isNotBlank() }.joinToString(" / ")
                if (beanLine.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = beanLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                if (isVietnamese) {
                    val note = entry.vietnameseDrip
                    if (note != null) {
                        Text(
                            text = "${note.style} · ${formatWeight(note.coffeeWeight)}g · 注水${note.totalWaterGrams}g · 炼乳${note.condensedMilkGrams}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "闷蒸 ${FrenchPressRecipeFormatManager.formatDuration(note.actualBloomSeconds)} · 注满 ${FrenchPressRecipeFormatManager.formatDuration(note.actualFillSeconds)} · 总用时 ${FrenchPressRecipeFormatManager.formatDuration(note.totalSeconds)}" +
                                (note.actualYieldMl?.let { " · 出液 ${it}ml" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (isPortable) {
                    val note = entry.portableCoffee
                    if (note != null) {
                        Text(
                            text = "${formatWeight(note.coffeeWeight)}g · 水温 ${note.waterTempMin}-${note.waterTempMax}°C · 加水 ${note.waterMl}ml · 目标浓缩 ${note.targetYieldMinG}-${note.targetYieldMaxG}g" +
                                (note.actualYieldG?.let { " · 实际 ${it}g" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "萃取 ${FrenchPressRecipeFormatManager.formatDuration(note.extractionSeconds)} · ${if (note.autoStopped) "自动停止" else "提前停止"} · 总用时 ${FrenchPressRecipeFormatManager.formatDuration(note.totalSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (isMokaPot) {
                    val note = entry.mokaPot
                    if (note != null) {
                        Text(
                            text = "${formatWeight(note.coffeeWeight)}g · 水温 ${note.waterTempMin}-${note.waterTempMax}°C · 目标出液 ${note.targetYieldMinMl}-${note.targetYieldMaxMl}ml" +
                                (note.actualYieldMl?.let { " · 实际 ${it}ml" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "加热 ${FrenchPressRecipeFormatManager.formatDuration(note.heatingSeconds)} · 出液 ${FrenchPressRecipeFormatManager.formatDuration(note.flowingSeconds)} · 降温 ${FrenchPressRecipeFormatManager.formatDuration(note.coolingSeconds)} · 总用时 ${FrenchPressRecipeFormatManager.formatDuration(note.totalSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else if (isFrenchPress) {
                    val note = entry.frenchPress
                    if (note != null) {
                        Text(
                            text = "${formatWeight(note.coffeeWeight)}g · ${note.waterRatio} · ${note.waterTemperature}°C · 注水${FrenchPressRecipeFormatManager.formatDuration(note.pourSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "浸泡 ${FrenchPressRecipeFormatManager.formatDuration(note.steepSeconds)}（实际 ${FrenchPressRecipeFormatManager.formatDuration(note.actualSteepSeconds)}） · 压萃 ${FrenchPressRecipeFormatManager.formatDuration(note.pressActualSeconds)} · 总用时 ${FrenchPressRecipeFormatManager.formatDuration(note.totalSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    val note = entry.pourOver
                    if (note != null) {
                        Text(
                            text = "${formatWeight(note.coffeeWeight)}g · ${note.waterRatio} · ${note.temperature}°C · 用时 ${formatSeconds(note.totalTime)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (entry.rating > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        for (i in 1..5) {
                            Icon(
                                if (i <= entry.rating) Icons.Default.Star else Icons.Outlined.Star,
                                contentDescription = null,
                                tint = if (i <= entry.rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                val sensory = buildSensoryText(entry)
                if (sensory.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = sensory,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (entry.review.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entry.review,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (entry.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "备注：${entry.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (photoPaths.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    com.driplab.app.ui.components.NotePhotoThumbnailStrip(
                        photoPaths = photoPaths,
                        height = 120.dp,
                        onClick = { viewerIndex = it }
                    )
                }

            }
        }
    }

    viewerIndex?.let { index ->
        com.driplab.app.ui.components.NotePhotoViewerDialog(
            photoPaths = photoPaths,
            initialIndex = index,
            onDismiss = { viewerIndex = null }
        )
    }
}

private fun buildSensoryText(entry: TimelineEntry): String {
    val parts = mutableListOf<String>()
    entry.acidity?.let { parts.add("酸 $it") }
    entry.sweetness?.let { parts.add("甜 $it") }
    entry.bitterness?.let { parts.add("苦 $it") }
    entry.body?.let { parts.add("醇 $it") }
    return parts.joinToString(" · ")
}

@Composable
private fun EditNoteDialog(
    note: BrewNote,
    onSave: (BrewNote) -> Unit,
    onDismiss: () -> Unit
) {
    var rating by remember { mutableStateOf(note.rating.toFloat()) }
    var review by remember { mutableStateOf(note.review) }
    var notes by remember { mutableStateOf(note.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("编辑「${note.recipeName}」") },
        text = {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("评分", style = MaterialTheme.typography.bodyMedium)
                    Row {
                        for (i in 1..5) {
                            IconButton(
                                onClick = { rating = i.toFloat() },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    if (i <= rating.toInt()) Icons.Default.Star else Icons.Outlined.Star,
                                    contentDescription = null,
                                    tint = if (i <= rating.toInt()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = review,
                    onValueChange = { review = it },
                    label = { Text("评价") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "粉量: ${formatWeight(note.coffeeWeight)}g | 水比: ${note.waterRatio} | 用时: ${formatSeconds(note.totalTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(note.copy(rating = rating.toInt(), review = review, notes = notes))
            }) { Text("保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private fun formatSeconds(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "${m}:${s.toString().padStart(2, '0')}"
}

private fun formatWeight(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
