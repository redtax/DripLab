package com.driplab.app.ui.bean

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.CoffeeBeanEntity
import java.io.File

@Composable
fun BeanImportConflictDialog(
    name: String,
    onAddNew: () -> Unit,
    onUpdateExisting: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("发现相同咖啡豆") },
        text = {
            Text(
                "豆仓中已有「${name.ifBlank { "未命名咖啡豆" }}」。\n" +
                    "· 新增不同豆种：需要修改品牌或豆种，保持豆仓中「品牌+豆种」唯一。\n" +
                    "· 更新原有豆种：逐条比对差异，确认后覆盖原有信息。"
            )
        },
        confirmButton = {
            Row {
                TextButton(onClick = onAddNew) { Text("新增不同豆种") }
                TextButton(onClick = onUpdateExisting) { Text("更新原有豆种") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
fun BeanImportUniqueDialog(
    initialBrand: String,
    initialSpecies: String,
    onConfirm: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var brand by remember { mutableStateOf(initialBrand) }
    var species by remember { mutableStateOf(initialSpecies) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新增不同豆种") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "请修改品牌或豆种，使豆仓中「品牌+豆种」不重复。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("品牌") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = species,
                    onValueChange = { species = it },
                    label = { Text("豆种 / 型号 / 俗名") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(brand, species) }) { Text("保存为已喝完豆") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

@Composable
fun BeanImportDiffDialog(
    existing: CoffeeBeanEntity,
    imported: CoffeeBeanEntity,
    onConfirm: (Map<String, String>, List<String>) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit
) {
    val diffs = remember(existing, imported) { BeanInfoFields.diffs(existing, imported) }
    val useImported = remember(existing.id) { mutableStateMapOf<String, Boolean>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("更新原有豆种 · 差异确认") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (diffs.isEmpty()) {
                    Text(
                        "信息内容无差异，确认后将保留原有信息。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                diffs.forEach { (field, oldValue, newValue) ->
                    val takeNew = useImported[field.key] == true
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = field.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        OptionRow("原有", oldValue, !takeNew) { useImported[field.key] = false }
                        OptionRow("导入", newValue, takeNew) { useImported[field.key] = true }
                    }
                }
                Text(
                    "照片不参与比对，可在「立即编辑」中查看并勾选保留。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val overrides = diffs
                    .filter { useImported[it.first.key] == true }
                    .associate { it.first.key to it.third }
                onConfirm(overrides, CoffeeBeanUtils.parsePhotoPaths(existing.photoPaths))
            }) { Text("确认覆盖") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onEdit) { Text("立即编辑") }
                TextButton(onClick = onDismiss) { Text("取消") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeanImportCompareDialog(
    existing: CoffeeBeanEntity,
    imported: CoffeeBeanEntity,
    onConfirm: (Map<String, String>, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val existingPhotos = remember(existing.photoPaths) { CoffeeBeanUtils.parsePhotoPaths(existing.photoPaths) }
    val importedPhotos = remember(imported.photoPaths) { CoffeeBeanUtils.parsePhotoPaths(imported.photoPaths) }
    val sources = remember(existing.id) { mutableStateMapOf<String, String>() }
    val customs = remember(existing.id) { mutableStateMapOf<String, String>() }
    val photoChecked = remember(existing.id) {
        mutableStateMapOf<String, Boolean>().apply {
            existingPhotos.forEach { put(it, true) }
            importedPhotos.forEach { if (!containsKey(it)) put(it, false) }
        }
    }
    fun effectiveValue(spec: BeanInfoField): String = when (sources[spec.key]) {
        "import" -> spec.get(imported)
        "custom" -> customs[spec.key].orEmpty()
        else -> spec.get(existing)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    title = { Text("原豆 / 导入 对比编辑", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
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
                    BeanInfoFields.all.forEach { spec ->
                        val oldValue = spec.get(existing)
                        val newValue = spec.get(imported)
                        val selected = sources[spec.key] ?: "existing"
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = spec.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OptionRow("原有", oldValue, selected == "existing") {
                                    sources[spec.key] = "existing"
                                }
                                OptionRow("导入", newValue, selected == "import") {
                                    sources[spec.key] = "import"
                                }
                                val multiLine = spec.key in setOf("note", "brewSuggestions", "flavors")
                                OutlinedTextField(
                                    value = customs[spec.key].orEmpty(),
                                    onValueChange = { text ->
                                        customs[spec.key] = text
                                        if (text.isNotBlank()) sources[spec.key] = "custom"
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("自定义编辑（填写后以此为准）", fontSize = 12.sp) },
                                    singleLine = !multiLine,
                                    minLines = if (multiLine) 2 else 1
                                )
                            }
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "照片（勾选要保留的照片）",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val allPhotos = existingPhotos.map { it to "原照片" } +
                                importedPhotos.filter { !existingPhotos.contains(it) }.map { it to "新照片" }
                            if (allPhotos.isEmpty()) {
                                Text(
                                    "暂无照片",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            allPhotos.forEach { (path, tag) ->
                                val bitmap = remember(path) {
                                    File(path).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.absolutePath) }
                                }
                                val checked = photoChecked[path] ?: false
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { photoChecked[path] = !checked },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { photoChecked[path] = it }
                                    )
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap.asImageBitmap(),
                                            contentDescription = tag,
                                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (tag == "原照片") {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val overrides = BeanInfoFields.all.mapNotNull { spec ->
                                val value = effectiveValue(spec)
                                if (value != spec.get(existing)) spec.key to value else null
                            }.toMap()
                            val photos = (existingPhotos + importedPhotos)
                                .distinct()
                                .filter { photoChecked[it] == true }
                            onConfirm(overrides, photos)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("确认并覆盖原记录", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun OptionRow(tag: String, value: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
            .then(
                if (selected) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value.ifBlank { "（空）" },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}
