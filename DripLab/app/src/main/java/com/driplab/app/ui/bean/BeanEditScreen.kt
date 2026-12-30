package com.driplab.app.ui.bean

import android.app.DatePickerDialog
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.bean.CoffeeBeanUtils
import com.driplab.app.core.database.entity.OptionLibraryEntity
import com.driplab.app.core.photo.NotePhotoUtils
import com.driplab.app.data.BeanLibraryCategory
import com.driplab.app.ui.components.NoteEditFormCard
import com.driplab.app.ui.components.NotePhotoThumbnailStrip
import com.driplab.app.ui.components.NotePhotoViewerDialog
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BeanEditScreen(
    beanId: Long,
    viewModel: BeanEditViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var pendingCameraPath by remember { mutableStateOf("") }

    LaunchedEffect(beanId) { viewModel.load(beanId) }

    LaunchedEffect(state.toast) {
        state.toast?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }

    var importStage by remember { mutableStateOf("") }
    LaunchedEffect(state.pendingImport) {
        if (state.pendingImport == null) importStage = ""
    }
    state.pendingImport?.let { pending ->
        val conflict = pending.conflict
        if (conflict != null) {
            val name = listOf(pending.entity.brand, pending.entity.species)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            when (importStage) {
                "unique" -> BeanImportUniqueDialog(
                    initialBrand = pending.entity.brand,
                    initialSpecies = pending.entity.species,
                    onConfirm = { brand, species -> viewModel.confirmImportUnique(brand, species) },
                    onDismiss = { viewModel.dismissImport() }
                )
                "diff" -> BeanImportDiffDialog(
                    existing = conflict,
                    imported = pending.entity,
                    onConfirm = { overrides, photos -> viewModel.applyImportMerge(conflict, overrides, photos) },
                    onEdit = { importStage = "compare" },
                    onDismiss = { viewModel.dismissImport() }
                )
                "compare" -> BeanImportCompareDialog(
                    existing = conflict,
                    imported = pending.entity,
                    onConfirm = { overrides, photos -> viewModel.applyImportMerge(conflict, overrides, photos) },
                    onDismiss = { importStage = "diff" }
                )
                else -> BeanImportConflictDialog(
                    name = name,
                    onAddNew = { importStage = "unique" },
                    onUpdateExisting = { importStage = "diff" },
                    onDismiss = { viewModel.dismissImport() }
                )
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (pendingCameraPath.isNotBlank()) {
            viewModel.onCameraResult(pendingCameraPath, success)
            pendingCameraPath = ""
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        viewModel.importPhotos(uris)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importHtml(uri)
    }

    fun launchCamera() {
        if (state.photoPaths.size >= CoffeeBeanUtils.MAX_PHOTOS) {
            Toast.makeText(context, "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片", Toast.LENGTH_SHORT).show()
            return
        }
        val file = NotePhotoUtils.createCameraFile(context, "bean")
        pendingCameraPath = file.absolutePath
        cameraLauncher.launch(NotePhotoUtils.cameraUri(context, file))
    }

    fun launchGallery() {
        val remaining = CoffeeBeanUtils.MAX_PHOTOS - state.photoPaths.size
        if (remaining <= 0) {
            Toast.makeText(context, "最多添加 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片", Toast.LENGTH_SHORT).show()
            return
        }
        galleryLauncher.launch("image/*")
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (state.beanId > 0) "编辑咖啡豆" else "添加咖啡豆",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (state.beanId <= 0) {
                        TextButton(onClick = {
                            importLauncher.launch(arrayOf("*/*"))
                        }) {
                            Text("一键导入", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { viewModel.save() }) {
                        Text("保存", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
                    }
                },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoteEditFormCard(title = "基本信息") {
                SelfLearningField(
                    label = "品牌",
                    value = state.brand,
                    onChange = { viewModel.setBrand(it) },
                    options = state.library[BeanLibraryCategory.BRAND].orEmpty(),
                    candidates = state.fieldCandidates[BeanLibraryCategory.BRAND].orEmpty()
                )
                SelfLearningField(
                    label = "产区",
                    value = state.region,
                    onChange = { viewModel.setRegion(it) },
                    options = state.library[BeanLibraryCategory.REGION].orEmpty(),
                    candidates = state.fieldCandidates[BeanLibraryCategory.REGION].orEmpty()
                )
                SelfLearningField(
                    label = "产地",
                    value = state.origin,
                    onChange = { viewModel.setOrigin(it) },
                    options = state.library[BeanLibraryCategory.ORIGIN].orEmpty(),
                    candidates = state.fieldCandidates[BeanLibraryCategory.ORIGIN].orEmpty()
                )
                SelfLearningField(
                    label = "品种",
                    value = state.variety,
                    onChange = { viewModel.setVariety(it) },
                    options = state.library[BeanLibraryCategory.VARIETY].orEmpty()
                )
                SelfLearningField(
                    label = "豆种 / 型号 / 俗名",
                    value = state.species,
                    onChange = { viewModel.setSpecies(it) },
                    options = state.library[BeanLibraryCategory.SPECIES].orEmpty()
                )
                SelfLearningField(
                    label = "烘焙度（可自由输入）",
                    value = state.roastLevel,
                    onChange = { viewModel.setRoastLevel(it) },
                    options = state.library[BeanLibraryCategory.ROAST].orEmpty()
                )
                SelfLearningField(
                    label = "处理法（可自由输入）",
                    value = state.processMethod,
                    onChange = { viewModel.setProcessMethod(it) },
                    options = state.library[BeanLibraryCategory.PROCESS].orEmpty()
                )
                DateField(
                    label = "购买时间",
                    millis = state.purchaseDate,
                    onChange = { viewModel.setPurchaseDate(it) }
                )
                DateField(
                    label = "烘焙时间",
                    millis = state.roastDate,
                    onChange = { viewModel.setRoastDate(it) }
                )
            }

            NoteEditFormCard(title = "库存与存放") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("计量单位", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(8.dp))
                    FilterChip(
                        selected = state.unit == CoffeeBeanUtils.UNIT_GRAM,
                        onClick = { viewModel.setUnit(CoffeeBeanUtils.UNIT_GRAM) },
                        label = { Text("克 (g)") }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    FilterChip(
                        selected = state.unit == CoffeeBeanUtils.UNIT_OUNCE,
                        onClick = { viewModel.setUnit(CoffeeBeanUtils.UNIT_OUNCE) },
                        label = { Text("盎司 (oz)") }
                    )
                }
                val unitLabel = if (state.unit == CoffeeBeanUtils.UNIT_OUNCE) "oz" else "g"
                OutlinedTextField(
                    value = state.totalText,
                    onValueChange = { viewModel.onTotalChange(it) },
                    label = { Text("总克数（$unitLabel）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = state.usedText,
                    onValueChange = { viewModel.onUsedChange(it) },
                    label = { Text("已用量（$unitLabel）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = state.remainingText,
                    onValueChange = { viewModel.onRemainingChange(it) },
                    label = { Text("剩余量（$unitLabel，可手填自动倒推已用量）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                SelfLearningField(
                    label = "存储位置（如：厨房柜子第二层）",
                    value = state.storageLocation,
                    onChange = { viewModel.setStorageLocation(it) },
                    options = state.library[BeanLibraryCategory.STORAGE].orEmpty()
                )

                Text(
                    "建议冲煮方案（自由文本，可多套）",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
                state.brewSuggestions.forEachIndexed { index, suggestion ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "方案 ${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                IconButton(
                                    onClick = { viewModel.removeSuggestion(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "删除方案",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = suggestion,
                                onValueChange = { viewModel.updateSuggestion(index, it) },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("例如：V60 15g / 92°C / 1:16，闷蒸 30s，三段注水") },
                                minLines = 2
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.addSuggestion() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("添加建议冲煮方案")
                }
            }

            NoteEditFormCard(title = "风味描述") {
                if (state.flavors.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        state.flavors.forEach { flavor ->
                            InputChip(
                                selected = false,
                                onClick = { viewModel.removeFlavor(flavor) },
                                label = { Text(flavor, fontSize = 12.sp) },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "移除风味",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                        }
                    }
                }
                FlavorInputRow(
                    value = state.flavorInput,
                    onChange = { viewModel.setFlavorInput(it) },
                    options = state.library[BeanLibraryCategory.FLAVOR].orEmpty(),
                    selected = state.flavors,
                    onAdd = { viewModel.addFlavor(it) }
                )
            }

            NoteEditFormCard(title = "生产与保质") {
                OutlinedTextField(
                    value = state.shelfLife,
                    onValueChange = { viewModel.setShelfLife(it) },
                    label = { Text("保质期（如：12 个月 / 至 2027-06）") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                SelfLearningField(
                    label = "产品标准代码",
                    value = state.standardCode,
                    onChange = { viewModel.setStandardCode(it) },
                    options = state.library[BeanLibraryCategory.STANDARD_CODE].orEmpty()
                )
                SelfLearningField(
                    label = "生产许可证编号",
                    value = state.licenseNumber,
                    onChange = { viewModel.setLicenseNumber(it) },
                    options = state.library[BeanLibraryCategory.LICENSE].orEmpty()
                )
                SelfLearningField(
                    label = "生产商（咖啡豆庄园）",
                    value = state.producer,
                    onChange = { viewModel.setProducer(it) },
                    options = state.library[BeanLibraryCategory.PRODUCER].orEmpty(),
                    candidates = state.fieldCandidates[BeanLibraryCategory.PRODUCER].orEmpty()
                )
                SelfLearningField(
                    label = "生产商地址",
                    value = state.producerAddress,
                    onChange = { viewModel.setProducerAddress(it) },
                    options = state.library[BeanLibraryCategory.PRODUCER_ADDRESS].orEmpty(),
                    candidates = state.fieldCandidates[BeanLibraryCategory.PRODUCER_ADDRESS].orEmpty()
                )
                SelfLearningField(
                    label = "处理站",
                    value = state.processingStation,
                    onChange = { viewModel.setProcessingStation(it) },
                    options = state.library[BeanLibraryCategory.PROCESSING_STATION].orEmpty()
                )
                SelfLearningField(
                    label = "烘焙商",
                    value = state.roaster,
                    onChange = { viewModel.setRoaster(it) },
                    options = state.library[BeanLibraryCategory.ROASTER].orEmpty()
                )
            }

            NoteEditFormCard(title = "备注") {
                OutlinedTextField(
                    value = state.note,
                    onValueChange = { viewModel.setNote(it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("记录开袋感受、养豆情况、下次购买提醒等") },
                    minLines = 3
                )
            }

            NoteEditFormCard(title = "照片记录（${state.photoPaths.size}/${CoffeeBeanUtils.MAX_PHOTOS}）") {
                if (state.photoPaths.isNotEmpty()) {
                    NotePhotoThumbnailStrip(
                        photoPaths = state.photoPaths,
                        height = 160.dp,
                        onClick = { viewerIndex = it }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.photoPaths.forEachIndexed { index, path ->
                            OutlinedButton(onClick = { viewModel.removePhoto(path) }) {
                                Icon(Icons.Default.Delete, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("删除第${index + 1}张", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                } else {
                    Text(
                        "还没有照片，可拍摄咖啡豆和包装记录",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { launchCamera() },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("拍照", fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = { launchGallery() },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("从相册选择", fontSize = 12.sp)
                    }
                }
                if (state.photoPaths.size >= CoffeeBeanUtils.MAX_PHOTOS) {
                    Text(
                        "已达到 ${CoffeeBeanUtils.MAX_PHOTOS} 张照片上限",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("已喝完（归档）", fontWeight = FontWeight.SemiBold)
                        Text(
                            "归档后默认不在豆仓列表显示，可随时恢复",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.archived,
                        onCheckedChange = { viewModel.setArchived(it) }
                    )
                }
            }

            Button(
                onClick = { viewModel.save() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("保存咖啡豆", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    viewerIndex?.let { index ->
        NotePhotoViewerDialog(
            photoPaths = state.photoPaths,
            initialIndex = index,
            onDismiss = { viewerIndex = null }
        )
    }
}

/** 返回匹配优先级：0 前缀、1 子串、2 顺序模糊匹配；不匹配返回 null */
private fun fuzzyMatchRank(query: String, candidate: String): Int? {
    if (query.isEmpty()) return 0
    if (candidate.startsWith(query, ignoreCase = true)) return 0
    if (candidate.contains(query, ignoreCase = true)) return 1
    var qi = 0
    var ci = 0
    while (qi < query.length && ci < candidate.length) {
        if (query[qi].equals(candidate[ci], ignoreCase = true)) qi++
        ci++
    }
    return if (qi == query.length) 2 else null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelfLearningField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    options: List<OptionLibraryEntity>,
    candidates: List<String> = emptyList()
) {
    var expanded by remember { mutableStateOf(false) }
    val query = value.trim()
    val matched = remember(options, query) {
        if (query.isEmpty()) {
            options
        } else {
            options.mapNotNull { option ->
                val rank = fuzzyMatchRank(query, option.value)
                if (rank != null && !option.value.equals(query, ignoreCase = true)) {
                    rank to option
                } else null
            }.sortedBy { it.first }.map { it.second }
        }
    }
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = value,
                onValueChange = { newValue ->
                    onChange(newValue)
                    val q = newValue.trim()
                    expanded = q.isNotEmpty() && options.any {
                        fuzzyMatchRank(q, it.value) != null &&
                            !it.value.equals(q, ignoreCase = true)
                    }
                },
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "选择词库")
                    }
                }
            )
            DropdownMenu(
                expanded = expanded && matched.isNotEmpty(),
                onDismissRequest = { expanded = false }
            ) {
                matched.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.value) },
                        onClick = {
                            onChange(option.value)
                            expanded = false
                        }
                    )
                }
            }
        }
        if (candidates.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "关联候选",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                candidates.forEach { candidate ->
                    FilterChip(
                        selected = false,
                        onClick = { onChange(candidate) },
                        label = { Text(candidate, fontSize = 11.sp) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun FlavorInputRow(
    value: String,
    onChange: (String) -> Unit,
    options: List<OptionLibraryEntity>,
    selected: List<String>,
    onAdd: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val query = value.trim()
    val available = remember(options, selected) {
        options.filter { !selected.contains(it.value) }
    }
    val matched = remember(available, query) {
        if (query.isEmpty()) {
            available
        } else {
            available.mapNotNull { option ->
                val rank = fuzzyMatchRank(query, option.value)
                if (rank != null && !option.value.equals(query, ignoreCase = true)) {
                    rank to option
                } else null
            }.sortedBy { it.first }.map { it.second }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            OutlinedTextField(
                value = value,
                onValueChange = { newValue ->
                    onChange(newValue)
                    val q = newValue.trim()
                    expanded = q.isNotEmpty() && available.any {
                        fuzzyMatchRank(q, it.value) != null &&
                            !it.value.equals(q, ignoreCase = true)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("输入/粘贴风味，如：柑橘、花香、圣女果", fontSize = 12.sp) },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { expanded = !expanded }) {
                        Icon(Icons.Default.ArrowDropDown, contentDescription = "选择风味词库")
                    }
                }
            )
            DropdownMenu(
                expanded = expanded && matched.isNotEmpty(),
                onDismissRequest = { expanded = false }
            ) {
                matched.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.value) },
                        onClick = {
                            onAdd(option.value)
                            expanded = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = { onAdd(value) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text("添加")
        }
    }
}

@Composable
private fun DateField(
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = formatted,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            modifier = Modifier.weight(1f),
            singleLine = true,
            trailingIcon = {
                IconButton(onClick = { openDatePicker(context, millis, onChange) }) {
                    Icon(Icons.Default.DateRange, contentDescription = "选择日期")
                }
            }
        )
        if (millis > 0L) {
            TextButton(onClick = { onChange(0L) }) { Text("清除", fontSize = 12.sp) }
        }
    }
}

private fun openDatePicker(context: Context, current: Long, onChange: (Long) -> Unit) {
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
