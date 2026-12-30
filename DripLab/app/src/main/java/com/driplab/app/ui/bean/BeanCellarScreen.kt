package com.driplab.app.ui.bean

import android.app.DatePickerDialog
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.bean.BeanShareUtils
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.data.BeanLibraryCategory
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeanCellarScreen(
    viewModel: BeanCellarViewModel = hiltViewModel(),
    onBack: () -> Unit,
    onAddBean: () -> Unit,
    onEditBean: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showLibrary by remember { mutableStateOf(false) }
    var detailBean by remember { mutableStateOf<CoffeeBeanEntity?>(null) }

    LaunchedEffect(state.toast) {
        state.toast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    val visibleBeans = remember(state.beans, state.query, state.sort, state.showArchived) {
        val query = state.query.trim()
        state.beans
            .filter { bean -> state.showArchived || !bean.archived }
            .filter { bean ->
                query.isEmpty() || listOf(
                    bean.species, bean.brand, bean.variety, bean.roastLevel,
                    bean.processMethod, bean.flavors, bean.storageLocation, bean.note
                ).any { it.contains(query, ignoreCase = true) }
            }
            .let { list ->
                when (state.sort) {
                    BeanSort.UPDATED_NEWEST -> list.sortedByDescending { it.updatedAt }
                    BeanSort.ROAST_NEWEST -> list.sortedByDescending { it.roastDate }
                    BeanSort.REMAINING_ASC -> list.sortedBy { it.remainingGrams }
                }
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的豆仓", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { showLibrary = true }) {
                        Text("词库", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddBean,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("添加豆子") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            OutlinedTextField(
                value = state.query,
                onValueChange = { viewModel.updateQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                placeholder = { Text("搜索豆种 / 品牌 / 风味 / 存储位置", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BeanSort.entries.forEach { sort ->
                    FilterChip(
                        selected = state.sort == sort,
                        onClick = { viewModel.setSort(sort) },
                        label = { Text(sort.label, fontSize = 12.sp) }
                    )
                }
                FilterChip(
                    selected = state.showArchived,
                    onClick = { viewModel.toggleShowArchived() },
                    label = { Text("含已喝完", fontSize = 12.sp) }
                )
            }

            if (visibleBeans.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.beans.isEmpty()) "豆仓还是空的，点击右下角添加第一包豆子" else "没有符合条件的咖啡豆",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 96.dp)
                ) {
                    items(visibleBeans, key = { it.id }) { bean ->
                        BeanCard(
                            bean = bean,
                            onClick = { detailBean = bean },
                            onEdit = { onEditBean(bean.id) },
                            onShare = {
                                if (!BeanShareUtils.shareBean(context, bean)) {
                                    Toast.makeText(context, "分享失败，请重试", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onToggleArchive = {
                                if (bean.archived) viewModel.requestRestore(bean) else viewModel.requestArchive(bean)
                            },
                            onDelete = { viewModel.requestDelete(bean) }
                        )
                    }
                }
            }
        }
    }

    if (showLibrary) {
        BeanLibraryDialog(
            library = state.library,
            onDeleteCustom = { viewModel.deleteCustomOption(it) },
            onDismiss = { showLibrary = false }
        )
    }

    detailBean?.let { bean ->
        BeanDetailDialog(
            bean = bean,
            consumptions = state.consumptions.filter { it.beanId == bean.id },
            onDismiss = { detailBean = null },
            onEdit = {
                detailBean = null
                onEditBean(bean.id)
            }
        )
    }

    state.archiveTarget?.let { target ->
        val unit = target.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
        var remainingText by remember(target.id) {
            mutableStateOf(CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(target.remainingGrams, unit)))
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissArchive() },
            title = { Text("喝完归档") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "「${beanTitle(target)}」当前剩余 " +
                            "${CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(target.remainingGrams, unit))}$unitLabel，" +
                            "确认已喝完并归档吗？"
                    )
                    OutlinedTextField(
                        value = remainingText,
                        onValueChange = { remainingText = it },
                        label = { Text("归档时剩余量（$unitLabel，可修改）") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    Text(
                        "归档后会记录一笔消费记录（购买时间 → 喝完时间）。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmArchive(remainingText) }) { Text("确认归档") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissArchive() }) { Text("取消") }
            }
        )
    }

    state.restoreTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissRestore() },
            title = { Text("恢复在喝") },
            text = { Text("「${beanTitle(target)}」已归档。请问是买了新的一袋，还是误操作恢复？") },
            confirmButton = {
                Row {
                    TextButton(onClick = { viewModel.chooseRestoreNewBag() }) { Text("买了新的一袋") }
                    TextButton(onClick = { viewModel.confirmRestoreMistake() }) { Text("误操作恢复") }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissRestore() }) { Text("取消") }
            }
        )
    }

    state.newBagTarget?.let { target ->
        val unit = target.displayUnit.ifBlank { CoffeeBeanUtils.UNIT_GRAM }
        val unitLabel = if (unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
        var purchaseDate by remember(target.id) { mutableStateOf(target.purchaseDate) }
        var roastDate by remember(target.id) { mutableStateOf(target.roastDate) }
        var totalText by remember(target.id) {
            mutableStateOf(
                if (target.totalGrams > 0f) {
                    CoffeeBeanUtils.formatAmount(CoffeeBeanUtils.fromGrams(target.totalGrams, unit))
                } else ""
            )
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissNewBag() },
            title = { Text("新的一袋信息") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "填写新一袋的购买时间、烘焙时间和总克数，确认后已用量归零、剩余量重置为新总量。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BeanDateField(
                        label = "购买时间",
                        millis = purchaseDate,
                        onChange = { purchaseDate = it }
                    )
                    BeanDateField(
                        label = "烘焙时间",
                        millis = roastDate,
                        onChange = { roastDate = it }
                    )
                    OutlinedTextField(
                        value = totalText,
                        onValueChange = { totalText = it },
                        label = { Text("新总克数（$unitLabel）") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmNewBag(purchaseDate, roastDate, totalText) }) {
                    Text("确认")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissNewBag() }) { Text("取消") }
            }
        )
    }

    state.deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissDelete() },
            title = { Text("删除咖啡豆") },
            text = { Text("确定删除「${beanTitle(target)}」吗？相关照片也会一并删除。") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmDelete() }) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissDelete() }) { Text("取消") }
            }
        )
    }
}

private fun beanTitle(bean: CoffeeBeanEntity): String =
    bean.species.ifBlank { bean.brand.ifBlank { "未命名咖啡豆" } }

@Composable
private fun BeanCard(
    bean: CoffeeBeanEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    val photoPaths = remember(bean.photoPaths) { CoffeeBeanUtils.parsePhotoPaths(bean.photoPaths) }
    val firstBitmap = remember(photoPaths) {
        photoPaths.firstOrNull()?.takeIf { File(it).exists() }?.let { BitmapFactory.decodeFile(it) }
    }
    val flavors = remember(bean.flavors) { CoffeeBeanUtils.parseFlavors(bean.flavors) }
    val subtitle = listOf(bean.roastLevel, bean.processMethod, bean.brand)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (bean.archived) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (firstBitmap != null) {
                    Image(
                        bitmap = firstBitmap.asImageBitmap(),
                        contentDescription = "咖啡豆照片",
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = beanTitle(bean),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (bean.archived) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "已喝完",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onShare,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = "分享咖啡豆",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "编辑咖啡豆",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "剩余 ${CoffeeBeanUtils.formatGrams(bean.remainingGrams)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (bean.totalGrams > 0f) {
                        Text(
                            text = "共 ${CoffeeBeanUtils.formatGrams(bean.totalGrams)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = roastFreshnessText(bean.roastDate),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (flavors.isNotEmpty()) {
                Text(
                    text = "风味：${flavors.joinToString("、")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (bean.storageLocation.isNotBlank()) {
                Text(
                    text = "存放：${bean.storageLocation}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onToggleArchive) {
                    Text(if (bean.archived) "恢复在喝" else "喝完归档", fontSize = 12.sp)
                }
                TextButton(onClick = onDelete) {
                    Text("删除", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun BeanDateField(
    label: String,
    millis: Long,
    onChange: (Long) -> Unit
) {
    val context = LocalContext.current
    val formatted = if (millis > 0L) {
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(millis))
    } else {
        "未选择"
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = formatted,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, fontSize = 12.sp) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { openBeanDatePicker(context, millis, onChange) }) {
                    Icon(Icons.Default.DateRange, contentDescription = "选择日期")
                }
            }
        )
        if (millis > 0L) {
            TextButton(onClick = { onChange(0L) }) { Text("清除", fontSize = 12.sp) }
        }
    }
}

private fun openBeanDatePicker(context: android.content.Context, current: Long, onChange: (Long) -> Unit) {
    val cal = Calendar.getInstance().apply { if (current > 0L) timeInMillis = current }
    DatePickerDialog(
        context,
        { _, year, month, day ->
            val picked = Calendar.getInstance().apply {
                set(year, month, day, 0, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
            onChange(picked.timeInMillis)
        },
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH),
        cal.get(Calendar.DAY_OF_MONTH)
    ).show()
}

private fun roastFreshnessText(roastDate: Long): String {
    if (roastDate <= 0L) return "未记录烘焙日期"
    val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(roastDate))
    val startCal = Calendar.getInstance().apply {
        timeInMillis = roastDate
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val todayCal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val days = ((todayCal.timeInMillis - startCal.timeInMillis) / 86_400_000L).toInt()
    return when {
        days < 0 -> "烘焙 $date（${-days} 天后）"
        days == 0 -> "烘焙 $date（今天）"
        days <= 45 -> "烘焙 $date（${days} 天）"
        else -> "烘焙 $date（${days} 天，建议尽快饮用）"
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun BeanLibraryDialog(
    library: List<OptionLibraryEntity>,
    onDeleteCustom: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf(BeanLibraryCategory.BRAND) }
    val options = remember(library, selectedCategory) {
        library.filter { it.category == selectedCategory }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("自学习词库管理") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "预设项不可删除；你手动输入过的内容会自动入库，可在这里移除自定义项。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BeanLibraryCategory.all.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(BeanLibraryCategory.label(category), fontSize = 11.sp) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        options.forEach { option ->
                            if (option.isPreset) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(option.value, fontSize = 11.sp) }
                                )
                            } else {
                                InputChip(
                                    selected = false,
                                    onClick = { onDeleteCustom(option.id) },
                                    label = { Text(option.value, fontSize = 11.sp) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "删除自定义项",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                    if (options.isEmpty()) {
                        Text(
                            "暂无词条",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("关闭") }
        }
    )
}
