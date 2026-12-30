package com.driplab.app.ui.bean

import android.graphics.BitmapFactory
import android.widget.Toast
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
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.driplab.app.core.bean.BeanShareUtils
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.BeanConsumptionEntity
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.ui.components.NotePhotoViewerDialog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeanDetailDialog(
    bean: CoffeeBeanEntity,
    consumptions: List<BeanConsumptionEntity>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit
) {
    var viewerIndex by remember(bean.id) { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val photoPaths = remember(bean.photoPaths) { CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths) }
    val flavors = remember(bean.flavors) { CoffeeBeanUtils.parseFlavors(bean.flavors) }
    val suggestions = remember(bean.brewSuggestions) { CoffeeBeanUtils.parseSuggestions(bean.brewSuggestions) }
    val unit = bean.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
    val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
    fun amount(grams: Float): String =
        "${CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(grams, unit))}$unitLabel"

    val title = bean.species.ifBlank {
        bean.brand.ifBlank { bean.variety.ifBlank { "未命名咖啡豆" } }
    }
    val subtitle = listOf(bean.roastLevel, bean.processMethod, bean.brand)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val coverBitmap = remember(photoPaths) {
        photoPaths.firstOrNull()?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
    }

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
                    title = { Text("咖啡豆详情", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                        }
                    },
                    actions = {
                        IconButton(onClick = {
                            if (!BeanShareUtils.shareBean(context, bean)) {
                                Toast.makeText(context, "分享失败，请重试", Toast.LENGTH_SHORT).show()
                            }
                        }) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = "分享咖啡豆",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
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
                                if (coverBitmap != null) {
                                    Image(
                                        bitmap = coverBitmap.asImageBitmap(),
                                        contentDescription = "咖啡豆照片",
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                        contentScale = ContentScale.Crop
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (bean.archived) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = "已喝完",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    if (subtitle.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StockTile("剩余", amount(bean.remainingGrams), Modifier.weight(1f))
                                StockTile("已用", amount(bean.usedGrams), Modifier.weight(1f))
                                StockTile("总量", amount(bean.totalGrams), Modifier.weight(1f))
                            }
                            if (bean.roastDate > 0L) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = roastFreshnessLabel(bean.roastDate),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // 基本信息
                    val basic = buildList {
                        if (bean.brand.isNotBlank()) add("品牌" to bean.brand)
                        if (bean.region.isNotBlank()) add("产区" to bean.region)
                        if (bean.origin.isNotBlank()) add("产地" to bean.origin)
                        if (bean.variety.isNotBlank()) add("品种" to bean.variety)
                        if (bean.species.isNotBlank()) add("豆种 / 型号 / 俗名" to bean.species)
                        if (bean.roastLevel.isNotBlank()) add("烘焙度" to bean.roastLevel)
                        if (bean.processMethod.isNotBlank()) add("处理法" to bean.processMethod)
                        if (bean.purchaseDate > 0L) add("购买时间" to formatDate(bean.purchaseDate))
                        if (bean.roastDate > 0L) add("烘焙时间" to formatDate(bean.roastDate))
                    }
                    if (basic.isNotEmpty()) {
                        DetailSection(title = "基本信息") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                basic.forEach { (label, value) -> InfoRow(label, value) }
                            }
                        }
                    }

                    // 库存与存放
                    val storage = buildList {
                        if (bean.storageLocation.isNotBlank()) add("存储位置" to bean.storageLocation)
                        if (bean.shelfLife.isNotBlank()) add("保质期" to bean.shelfLife)
                    }
                    if (storage.isNotEmpty() || suggestions.isNotEmpty()) {
                        DetailSection(title = "库存与存放") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                storage.forEach { (label, value) -> InfoRow(label, value) }
                                if (suggestions.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "建议冲煮方案",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    suggestions.forEachIndexed { index, suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = "${index + 1}.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = suggestion,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 风味描述
                    if (flavors.isNotEmpty()) {
                        DetailSection(title = "风味描述") {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                flavors.forEach { flavor ->
                                    Text(
                                        text = flavor,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier
                                            .background(
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                                RoundedCornerShape(10.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 生产与保质
                    val production = buildList {
                        if (bean.standardCode.isNotBlank()) add("产品标准代码" to bean.standardCode)
                        if (bean.licenseNumber.isNotBlank()) add("生产许可证编号" to bean.licenseNumber)
                        if (bean.producer.isNotBlank()) add("生产商" to bean.producer)
                        if (bean.producerAddress.isNotBlank()) add("生产商地址" to bean.producerAddress)
                        if (bean.processingStation.isNotBlank()) add("处理站" to bean.processingStation)
                        if (bean.roaster.isNotBlank()) add("烘焙商" to bean.roaster)
                    }
                    if (production.isNotEmpty()) {
                        DetailSection(title = "生产信息") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                production.forEach { (label, value) -> InfoRow(label, value) }
                            }
                        }
                    }

                    // 备注
                    DetailSection(title = "备注") {
                        Text(
                            text = bean.note.ifBlank { "暂无备注" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (bean.note.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }

                    BeanConsumptionSection(consumptions = consumptions)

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
                                            contentDescription = "咖啡豆照片 ${index + 1}",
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
private fun BeanConsumptionSection(consumptions: List<BeanConsumptionEntity>) {
    DetailSection(title = "消费记录（${consumptions.size}）") {
        if (consumptions.isEmpty()) {
            Text(
                text = "暂无消费记录，喝完归档后会自动记录。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                consumptions.forEach { record ->
                    val unit = record.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
                    val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
                    val totalText = "${CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(record.totalGrams, unit))}$unitLabel"
                    val span = if (record.purchaseDate > 0L && record.finishedAt > record.purchaseDate) {
                        formatSpan(record.finishedAt - record.purchaseDate)
                    } else {
                        "—"
                    }
                    val snapshot = listOf(record.brand, record.species, record.variety)
                        .filter { it.isNotBlank() }
                        .joinToString(" · ")
                        .ifBlank { "未命名咖啡豆" }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                RoundedCornerShape(10.dp)
                            )
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = snapshot,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "总量 $totalText",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        val purchase = if (record.purchaseDate > 0L) formatDate(record.purchaseDate) else "购买时间未填"
                        Text(
                            text = "$purchase → ${formatDate(record.finishedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "用时跨度 $span",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                val totalGramsSum = consumptions.sumOf { it.totalGrams.toDouble() }.toFloat()
                val spanSum = consumptions.sumOf { record ->
                    if (record.purchaseDate > 0L && record.finishedAt > record.purchaseDate) {
                        record.finishedAt - record.purchaseDate
                    } else {
                        0L
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "总消费 ${CoffeeBeanUtils.formatGrams(totalGramsSum)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "总覆盖跨度 ${formatSpan(spanSum)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun formatSpan(millis: Long): String {
    if (millis <= 0L) return "0 天"
    val days = millis / 86_400_000L
    val hours = (millis % 86_400_000L) / 3_600_000L
    return when {
        days > 0 && hours > 0 -> "$days 天 $hours 小时"
        days > 0 -> "$days 天"
        hours > 0 -> "$hours 小时"
        else -> "不足 1 小时"
    }
}

@Composable
private fun StockTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(
                MaterialTheme.colorScheme.surface.copy(alpha = 0.75f),
                RoundedCornerShape(12.dp)
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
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

private fun formatDate(millis: Long): String =
    SimpleDateFormat("yyyy年M月d日", Locale.getDefault()).format(Date(millis))

private fun roastFreshnessLabel(roastDate: Long): String {
    val date = formatDate(roastDate)
    val startCal = java.util.Calendar.getInstance().apply {
        timeInMillis = roastDate
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val todayCal = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    val days = ((todayCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt()
    return when {
        days < 0 -> "烘焙 $date（${-days} 天后）"
        days == 0 -> "烘焙 $date（今天）"
        days <= 45 -> "烘焙 $date（${days} 天）"
        else -> "烘焙 $date（${days} 天，建议尽快饮用）"
    }
}
