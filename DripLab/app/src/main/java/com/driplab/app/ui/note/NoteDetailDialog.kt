package com.driplab.app.ui.note

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.driplab.app.core.photo.NotePhotoUtils
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.ui.components.NotePhotoViewerDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteDetailDialog(
    entry: TimelineEntry,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    var viewerIndex by remember(entry.key) { mutableStateOf<Int?>(null) }
    val photoPaths = remember(entry.photoPath, entry.photoPaths) {
        NotePhotoUtils.parsePhotoPaths(entry.photoPath, entry.photoPaths)
    }
    val methodLabel = methodLabelOf(entry.method)
    val beanLine = listOf(
        entry.beanBrand,
        entry.beanSpecies,
        entry.beanRoastLevel,
        entry.beanProcessMethod
    ).filter { it.isNotBlank() }.joinToString(" / ")
    val params = buildDetailParams(entry)
    val dateTime = SimpleDateFormat("yyyy年M月d日 HH:mm", Locale.getDefault()).format(Date(entry.brewDate))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("笔记详情", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        TextButton(onClick = onEdit) {
                            Text("编辑", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        titleContentColor = MaterialTheme.colorScheme.onPrimary
                    )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 头部卡片
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = methodLabel,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = dateTime,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = entry.recipeName.ifBlank { "未命名冲煮" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (beanLine.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = beanLine,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            if (entry.rating > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    for (i in 1..5) {
                                        Icon(
                                            if (i <= entry.rating) Icons.Default.Star else Icons.Outlined.Star,
                                            contentDescription = null,
                                            tint = if (i <= entry.rating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${entry.rating} 分",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 冲煮参数
                    if (params.isNotEmpty()) {
                        DetailSection(title = "冲煮参数") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                params.forEach { (label, value) ->
                                    Column(
                                        modifier = Modifier
                                            .background(
                                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 风味与评价
                    DetailSection(title = "风味与评价") {
                        val sensory = buildList {
                            entry.acidity?.let { add("酸度" to it) }
                            entry.sweetness?.let { add("甜度" to it) }
                            entry.bitterness?.let { add("苦度" to it) }
                            entry.body?.let { add("醇厚度" to it) }
                        }
                        if (sensory.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                sensory.forEach { (label, score) ->
                                    Row(
                                        modifier = Modifier
                                            .background(
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(label, style = MaterialTheme.typography.labelMedium)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "$score/5",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        Text(
                            text = "整体评价",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.review.ifBlank { "暂未填写评价" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (entry.review.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "备注",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = entry.notes.ifBlank { "暂无备注" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (entry.notes.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 照片记录
                    if (photoPaths.isNotEmpty()) {
                        DetailSection(title = "照片记录（${photoPaths.size}）") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                photoPaths.forEachIndexed { index, path ->
                                    val bitmap = remember(path) {
                                        File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
                                    }
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = "冲煮照片 ${index + 1}",
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 140.dp, max = 360.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                                .clickable { viewerIndex = index },
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    viewerIndex?.let { index ->
        NotePhotoViewerDialog(
            photoPaths = photoPaths,
            initialIndex = index,
            onDismiss = { viewerIndex = null }
        )
    }
}

@Composable
private fun DetailSection(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

private fun methodLabelOf(method: BrewMethod): String = when (method) {
    BrewMethod.POUR_OVER -> "手冲"
    BrewMethod.FRENCH_PRESS -> "法压壶"
    BrewMethod.VIETNAM_DRIP -> "越南滴滤"
    BrewMethod.MOKA_POT -> "摩卡壶"
    BrewMethod.PORTABLE_COFFEE -> "便携咖啡"
    else -> method.name
}

private fun fmtDuration(seconds: Int): String =
    FrenchPressRecipeFormatManager.formatDuration(seconds)

private fun fmtWeight(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString()
    else String.format(Locale.US, "%.1f", value)

private fun buildDetailParams(entry: TimelineEntry): List<Pair<String, String>> {
    val list = mutableListOf<Pair<String, String>>()
    when (entry.method) {
        BrewMethod.POUR_OVER -> entry.pourOver?.let { note ->
            list.add("粉量" to "${fmtWeight(note.coffeeWeight)} g")
            if (note.waterRatio.isNotBlank()) list.add("粉水比" to note.waterRatio)
            if (note.temperature > 0) list.add("水温" to "${note.temperature}°C")
            list.add("总用时" to fmtDuration(note.totalTime))
            if (note.startTimeMillis > 0) {
                list.add("开始时间" to SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(note.startTimeMillis)))
            }
            if (note.endTimeMillis > 0) {
                list.add("结束时间" to SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(note.endTimeMillis)))
            }
        }
        BrewMethod.FRENCH_PRESS -> entry.frenchPress?.let { note ->
            list.add("粉量" to "${fmtWeight(note.coffeeWeight)} g")
            if (note.waterRatio.isNotBlank()) list.add("粉水比" to note.waterRatio)
            if (note.waterTemperature > 0) list.add("水温" to "${note.waterTemperature}°C")
            if (note.grindSize.isNotBlank()) list.add("研磨度" to note.grindSize)
            list.add("注水时长" to fmtDuration(note.pourSeconds))
            list.add("计划浸泡" to fmtDuration(note.steepSeconds))
            list.add("实际浸泡" to fmtDuration(note.actualSteepSeconds))
            list.add("压萃时长" to fmtDuration(note.pressActualSeconds))
            list.add("总用时" to fmtDuration(note.totalSeconds))
        }
        BrewMethod.VIETNAM_DRIP -> entry.vietnameseDrip?.let { note ->
            if (note.style.isNotBlank()) list.add("风格" to note.style)
            list.add("粉量" to "${fmtWeight(note.coffeeWeight)} g")
            list.add("总注水" to "${note.totalWaterGrams} g")
            list.add("炼乳" to "${note.condensedMilkGrams} g")
            if (note.grindSize.isNotBlank()) list.add("研磨度" to note.grindSize)
            list.add("闷蒸时长" to fmtDuration(note.actualBloomSeconds))
            list.add("注满时长" to fmtDuration(note.actualFillSeconds))
            list.add("总用时" to fmtDuration(note.totalSeconds))
            note.actualYieldMl?.let { list.add("实际出液" to "${it} ml") }
        }
        BrewMethod.MOKA_POT -> entry.mokaPot?.let { note ->
            list.add("粉量" to "${fmtWeight(note.coffeeWeight)} g")
            if (note.grindSize.isNotBlank()) list.add("研磨度" to note.grindSize)
            list.add("水温" to "${note.waterTempMin}-${note.waterTempMax}°C")
            list.add("目标出液" to "${note.targetYieldMinMl}-${note.targetYieldMaxMl} ml")
            note.actualYieldMl?.let { list.add("实际出液" to "${it} ml") }
            list.add("加热时长" to fmtDuration(note.heatingSeconds))
            list.add("出液时长" to fmtDuration(note.flowingSeconds))
            list.add("降温时长" to fmtDuration(note.coolingSeconds))
            list.add("总用时" to fmtDuration(note.totalSeconds))
        }
        BrewMethod.PORTABLE_COFFEE -> entry.portableCoffee?.let { note ->
            list.add("粉量" to "${fmtWeight(note.coffeeWeight)} g")
            if (note.grindSize.isNotBlank()) list.add("研磨度" to note.grindSize)
            list.add("水温" to "${note.waterTempMin}-${note.waterTempMax}°C")
            list.add("加水" to "${note.waterMl} ml")
            list.add("目标浓缩" to "${note.targetYieldMinG}-${note.targetYieldMaxG} g")
            note.actualYieldG?.let { list.add("实际出液" to "${it} g") }
            list.add("萃取时长" to fmtDuration(note.extractionSeconds))
            list.add("停止方式" to if (note.autoStopped) "自动停止" else "提前停止")
            list.add("总用时" to fmtDuration(note.totalSeconds))
        }
        else -> Unit
    }
    return list
}
