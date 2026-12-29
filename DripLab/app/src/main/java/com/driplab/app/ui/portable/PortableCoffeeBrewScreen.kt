package com.driplab.app.ui.portable

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.R
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.PortableCoffeeRecipe
import java.io.File

private data class PortableStepInfo(val number: Int, val title: String, val desc: String)

private val portableSteps = listOf(
    PortableStepInfo(1, "预热", "空放一次热水冲粉仓、接杯，擦干粉碗"),
    PortableStepInfo(2, "装粉", "15g 咖啡粉轻晃布粉，压粉勺垂直八成力压平，上方留空隙"),
    PortableStepInfo(3, "组装", "粉仓定位卡好、旋紧到位"),
    PortableStepInfo(4, "加水", "加 70ml 温水（92℃ 左右），盖好"),
    PortableStepInfo(5, "萃取", "长按 3 秒启动，30 秒自动停止；看颜色变浅发白可提前停"),
    PortableStepInfo(6, "收尾", "做完立刻拆粉仓冲洗")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortableCoffeeBrewScreen(
    viewModel: PortableCoffeeBrewViewModel = hiltViewModel(),
    onOpenRecipeLibrary: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var cameraPath by remember { mutableStateOf<String?>(null) }
    var yieldInput by remember { mutableStateOf("") }
    var showVideo by remember { mutableStateOf(false) }
    var showAdjust by remember { mutableStateOf(false) }
    var showNoScale by remember { mutableStateOf(false) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = cameraPath
        if (success && path != null) viewModel.onPhotoCaptured(path) else viewModel.onCameraCancelled()
    }

    val launchCamera: () -> Unit = {
        try {
            val dir = File(context.filesDir, "brew_photos").apply { mkdirs() }
            val file = File(dir, "pc_${System.currentTimeMillis()}.jpg")
            cameraPath = file.absolutePath
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开相机", Toast.LENGTH_SHORT).show()
            viewModel.onCameraCancelled()
        }
    }

    LaunchedEffect(state.toastMessage) {
        state.toastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    LaunchedEffect(state.showYieldPrompt) {
        if (state.showYieldPrompt) yieldInput = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "便携咖啡机冲煮",
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                },
                actions = {
                    TextButton(onClick = onOpenRecipeLibrary) {
                        Text("配方库", color = MaterialTheme.colorScheme.onPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.alertMode != AlertMode.STANDARD) {
                PortableBanner(
                    text = "当前提示模式: ${state.alertMode.displayName}（${if (state.alertMode.hasSound) "有" else "无"}声音）",
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            PortableRecipeSummaryCard(
                recipe = state.recipe,
                onOpenRecipeLibrary = onOpenRecipeLibrary,
                onOpenVideo = { showVideo = true }
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (state.prepPrompt.isNotEmpty()) {
                PortableBanner(
                    text = state.prepPrompt,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            PortableControlSection(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.voicePrompt.isNotEmpty()) {
                PortableBanner(
                    text = state.voicePrompt,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (state.phase != PortableCoffeePhase.IDLE) {
                PortableCountdownCard(state = state)
                Spacer(modifier = Modifier.height(12.dp))
            }

            PortableStepTrackCard(state = state)
            Spacer(modifier = Modifier.height(12.dp))

            CollapsibleInfoCard(
                title = "快速微调（一次只改一项）",
                expanded = showAdjust,
                onToggle = { showAdjust = !showAdjust }
            ) {
                InfoLine("流得飞快、味道酸薄", "磨细一格、压得太松")
                InfoLine("很难出液、流很慢、焦苦", "磨粗一格、压得太紧")
                InfoLine("通道斑驳、一边快一边慢", "布粉不均匀、压粉歪了或粉中有结块")
            }
            Spacer(modifier = Modifier.height(8.dp))

            CollapsibleInfoCard(
                title = "无秤简易版（出门应急）",
                expanded = showNoScale,
                onToggle = { showNoScale = !showNoScale }
            ) {
                InfoLine("粉", "配套勺两平勺，抖匀轻压")
                InfoLine("水", "加到 70ml 刻度附近")
                InfoLine("研磨", "5–10 格起步")
                InfoLine("萃取", "看颜色，深棕蜂蜜色流到变浅就收")
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showVideo) {
        PortableVideoDialog(onDismiss = { showVideo = false })
    }

    if (state.showEndConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEndConfirm() },
            title = { Text("结束冲煮") },
            text = { Text("当前便携咖啡机冲煮尚未完成，结束后不会生成笔记，是否继续？") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmEnd() }) {
                    Text("结束", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissEndConfirm() }) { Text("取消") }
            }
        )
    }

    if (state.showBeanPicker) {
        com.driplab.app.ui.components.BeanSelectionDialog(
            beans = state.beans,
            selectedBeanId = state.selectedBean?.id,
            requiredGrams = state.recipe?.coffeeWeight ?: 0f,
            onConfirm = { bean -> viewModel.confirmBeanSelection(bean) },
            onDismiss = { viewModel.dismissBeanPicker() }
        )
    }

    if (state.showPhotoPrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.skipPhoto() },
            title = { Text("拍照记录") },
            text = { Text("笔记已自动记录，是否拍照加入本次笔记？") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissPhotoPromptForCamera()
                    launchCamera()
                }) { Text("拍照记录") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.skipPhoto() }) { Text("跳过") }
            }
        )
    }

    if (state.showPhotoConfirm) {
        val pendingPath = state.pendingPhotoPath
        val bitmap = remember(pendingPath) {
            pendingPath?.takeIf { it.isNotBlank() }?.let { BitmapFactory.decodeFile(it) }
        }
        AlertDialog(
            onDismissRequest = { viewModel.skipPhoto() },
            title = { Text("照片已拍摄") },
            text = {
                Column {
                    Text("是否将照片加入本次笔记？")
                    Spacer(modifier = Modifier.height(8.dp))
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "冲煮照片预览",
                            modifier = Modifier.fillMaxWidth().height(160.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        viewModel.discardPendingPhoto()
                        launchCamera()
                    }) { Text("重拍") }
                    TextButton(onClick = { viewModel.skipPhoto() }) { Text("跳过") }
                    TextButton(onClick = { viewModel.confirmPhotoIncluded() }) { Text("加入笔记") }
                }
            }
        )
    }

    if (state.showYieldPrompt) {
        AlertDialog(
            onDismissRequest = { viewModel.skipYield() },
            title = { Text("实际浓缩量（可选）") },
            text = {
                Column {
                    val recipe = state.recipe
                    if (recipe != null) {
                        Text(
                            "目标浓缩 ${recipe.targetYieldMinG}-${recipe.targetYieldMaxG}g，可填写实际浓缩量并更新本次笔记；跳过则保持原记录。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = yieldInput,
                        onValueChange = { yieldInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("实际浓缩量 (g)") },
                        placeholder = { Text("如 28") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmYield(yieldInput) }) { Text("更新笔记") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.skipYield() }) { Text("跳过") }
            }
        )
    }
}

@Composable
private fun PortableRecipeSummaryCard(
    recipe: PortableCoffeeRecipe?,
    onOpenRecipeLibrary: () -> Unit,
    onOpenVideo: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    recipe?.name ?: "未选择配方",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onOpenRecipeLibrary) { Text("切换配方") }
            }
            if (recipe != null) {
                Text(
                    "${formatWeight(recipe.coffeeWeight)}g · 水温 ${recipe.waterTempMin}-${recipe.waterTempMax}°C · 加水 ${recipe.waterMl}ml",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    "目标浓缩 ${recipe.targetYieldMinG}-${recipe.targetYieldMaxG}g · ${recipe.autoStopSeconds} 秒自动停止",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (recipe.grindSize.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "研磨：${recipe.grindSize}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (recipe.equipment.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "器具：${recipe.equipment}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onOpenVideo,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.VideoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("新手教学视频")
            }
        }
    }
}

@Composable
private fun PortableControlSection(
    state: PortableCoffeeBrewUiState,
    viewModel: PortableCoffeeBrewViewModel
) {
    when (state.phase) {
        PortableCoffeePhase.IDLE -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.onPrepareClick() },
                    modifier = Modifier.weight(1f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Text("准备", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
                Button(
                    onClick = { viewModel.startBrewing() },
                    enabled = state.prepDone,
                    modifier = Modifier.weight(3f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("开始冲煮", style = MaterialTheme.typography.titleMedium, maxLines = 1)
                }
            }
        }
        PortableCoffeePhase.EXTRACTING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { viewModel.requestEnd() },
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Text("结束操作", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    onClick = { viewModel.stopEarly() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("提前停止", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        PortableCoffeePhase.COMPLETE -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (state.noteSaved) "冲煮完成，已自动记录笔记" else "冲煮完成，正在记录笔记…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.resetCompleted() }) { Text("再来一次") }
            }
        }
    }
}

@Composable
private fun PortableCountdownCard(state: PortableCoffeeBrewUiState) {
    val recipe = state.recipe
    val total = (recipe?.autoStopSeconds ?: 30).coerceAtLeast(1)
    val progress = state.remainingSeconds.toFloat() / total
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                when (state.phase) {
                    PortableCoffeePhase.EXTRACTING -> "萃取倒计时"
                    PortableCoffeePhase.COMPLETE -> if (state.autoStopped) "30 秒自动停止" else "已提前停止"
                    else -> ""
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                formatClock(state.remainingSeconds),
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                color = if (state.phase == PortableCoffeePhase.EXTRACTING && state.remainingSeconds <= 10)
                    MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            if (state.phase == PortableCoffeePhase.EXTRACTING) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            recipe?.let {
                Text(
                    "目标浓缩 ${it.targetYieldMinG}-${it.targetYieldMaxG}g（1:1.6～1:2）· 已萃取 ${FrenchPressRecipeFormatManager.formatDuration(state.elapsedSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (state.phase == PortableCoffeePhase.EXTRACTING)
                    "看到金黄棕 crema 流出；后半段发白或到达目标量就点「提前停止」"
                else "请立刻拆开粉仓冲洗，避免残渣干结",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PortableStepTrackCard(state: PortableCoffeeBrewUiState) {
    val currentStep = when (state.phase) {
        PortableCoffeePhase.IDLE -> 0
        PortableCoffeePhase.EXTRACTING -> 5
        PortableCoffeePhase.COMPLETE -> 6
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("极简六步", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            portableSteps.forEach { item ->
                val completed = item.number < currentStep || state.phase == PortableCoffeePhase.COMPLETE
                val isCurrent = item.number == currentStep && state.phase != PortableCoffeePhase.COMPLETE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surface,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = when {
                            completed -> MaterialTheme.colorScheme.primary
                            isCurrent -> MaterialTheme.colorScheme.secondary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${item.number}. ${item.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            item.desc,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollapsibleInfoCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Icon(
                    if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (expanded) "收起" else "展开",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) { content() }
            }
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            "$label：",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun PortableBanner(text: String, container: Color, content: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = content)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodySmall, color = content)
        }
    }
}

@Composable
private fun PortableVideoDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var videoView by remember { mutableStateOf<VideoView?>(null) }
    val videoUri = remember {
        Uri.parse("android.resource://${context.packageName}/${R.raw.portable_coffee_tutorial}")
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setVideoURI(videoUri)
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            start()
                        }
                        videoView = this
                    }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextButton(onClick = {
                    videoView?.let {
                        if (it.isPlaying) it.pause() else it.start()
                    }
                }) {
                    Text("播放/暂停", color = Color.White)
                }
                TextButton(onClick = {
                    videoView?.seekTo(0)
                    videoView?.start()
                }) {
                    Text("重播", color = Color.White)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "关闭", tint = Color.White)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            videoView?.stopPlayback()
        }
    }
}

private fun formatClock(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "${m}:${s.toString().padStart(2, '0')}"
}

private fun formatWeight(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
