package com.driplab.app.ui.vietnamdrip

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.VietnameseDripRecipe
import java.io.File

private data class VnStep(val number: Int, val title: String, val desc: String)

private val vnSteps = listOf(
    VnStep(1, "预热", "杯内放炼乳，坐热水温杯"),
    VnStep(2, "装粉", "15g 入滤仓，轻振两三下"),
    VnStep(3, "预吸水", "滤仓坐热水吸 5–10 秒，手动完成"),
    VnStep(4, "闷蒸", "注水至刚没过粉面，倒计时"),
    VnStep(5, "注满", "装压板固定，注满至仓口，盖盖"),
    VnStep(6, "压板", "水位剩 2/3 时匀速压到底"),
    VnStep(7, "滴完", "总时长窗口 300–420 秒，手动完成"),
    VnStep(8, "搅匀", "趁热把咖啡与炼乳搅到底"),
    VnStep(9, "冰镇", "倒入满冰杯，再搅一次")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VietnameseDripBrewScreen(
    viewModel: VietnameseDripBrewViewModel = hiltViewModel(),
    onOpenRecipeLibrary: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var cameraPath by remember { mutableStateOf<String?>(null) }
    var cameraUri by remember { mutableStateOf<Uri?>(null) }
    var yieldInput by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = cameraPath
        if (success && path != null) viewModel.onPhotoCaptured(path) else viewModel.onCameraCancelled()
    }

    val launchCamera: () -> Unit = {
        try {
            val dir = File(context.filesDir, "brew_photos").apply { mkdirs() }
            val file = File(dir, "vn_${System.currentTimeMillis()}.jpg")
            cameraPath = file.absolutePath
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraUri = uri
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
                        text = "越南滴滤冲煮",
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
                VnBanner(
                    text = "当前提示模式: ${state.alertMode.displayName}（${if (state.alertMode.hasSound) "有" else "无"}声音）",
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            VietnamRecipeSummaryCard(recipe = state.recipe, onOpenRecipeLibrary = onOpenRecipeLibrary)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.prepPrompt.isNotEmpty()) {
                VnBanner(
                    text = state.prepPrompt,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            VnControlSection(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.voicePrompt.isNotEmpty()) {
                VnBanner(
                    text = state.voicePrompt,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            StepTrackCard(currentStep = state.currentStep)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.phase != VietnameseDripPhase.IDLE) {
                VnTimerWindowCard(state = state)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showEndConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEndConfirm() },
            title = { Text("结束冲煮") },
            text = { Text("当前越南滴滤冲煮尚未完成，结束后不会生成笔记，是否继续？") },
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
            text = { Text("是否拍照记录本次冲煮？") },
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
            title = { Text("实际出液量（可选）") },
            text = {
                Column {
                    val recipe = state.recipe
                    if (recipe != null) {
                        Text(
                            "目标出液 ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}g，可填写实际出液量；跳过也可生成笔记。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = yieldInput,
                        onValueChange = { yieldInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("实际出液量 (ml/g)") },
                        placeholder = { Text("如 95") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmYield(yieldInput) }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.skipYield() }) { Text("跳过") }
            }
        )
    }
}

@Composable
private fun VietnamRecipeSummaryCard(
    recipe: VietnameseDripRecipe?,
    onOpenRecipeLibrary: () -> Unit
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
                    "${recipe.style} · ${formatWeight(recipe.coffeeWeight)}g · ${recipe.waterRatio} · 注水${recipe.totalWaterGrams}g · 出液${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "炼乳 ${recipe.condensedMilkGrams}g · 水温 ${recipe.waterTempMin}-${recipe.waterTempMax}°C · 闷蒸 ${FrenchPressRecipeFormatManager.formatDuration(recipe.bloomSeconds)} / 注满 ${FrenchPressRecipeFormatManager.formatDuration(recipe.fillSeconds)} / 总时长 ${recipe.totalMinSeconds}-${recipe.totalMaxSeconds} 秒",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (recipe.equipment.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "器具：${recipe.equipment}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (recipe.iceNote.isNotBlank()) {
                    Text(
                        "冰镇：${recipe.iceNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (recipe.toppingNote.isNotBlank()) {
                    Text(
                        "顶料：${recipe.toppingNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun StepTrackCard(currentStep: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("冲煮流程轨道", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            vnSteps.forEach { step ->
                val completed = step.number < currentStep
                val isCurrent = step.number == currentStep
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
                            "${step.number}. ${step.title}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                            color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            step.desc,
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
private fun VnControlSection(
    state: VietnameseDripBrewUiState,
    viewModel: VietnameseDripBrewViewModel
) {
    when (state.phase) {
        VietnameseDripPhase.IDLE -> {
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
        VietnameseDripPhase.PRE_ABSORB -> {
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
                    onClick = { viewModel.completePreAbsorb() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("完成预吸水", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        VietnameseDripPhase.BLOOM, VietnameseDripPhase.FILL -> {
            OutlinedButton(
                onClick = { viewModel.requestEnd() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("结束操作", color = MaterialTheme.colorScheme.error)
            }
        }
        VietnameseDripPhase.DRIPPING -> {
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
                    onClick = { viewModel.finishDrip() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("滴滤完成", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        VietnameseDripPhase.COMPLETE -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (state.noteSaved) "冲煮完成，已生成笔记" else "冲煮完成，正在记录笔记…",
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
private fun VnTimerWindowCard(state: VietnameseDripBrewUiState) {
    val recipe = state.recipe
    val totalMin = recipe?.totalMinSeconds ?: 300
    val totalMax = recipe?.totalMaxSeconds ?: 420
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (state.phase) {
                VietnameseDripPhase.PRE_ABSORB -> {
                    Text("预吸水阶段", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "5–10 秒，手动点击「完成预吸水」",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                VietnameseDripPhase.BLOOM -> {
                    Text("闷蒸倒计时", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        formatClock(state.remainingSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("最后 10 秒特殊提示音", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VietnameseDripPhase.FILL -> {
                    Text("注满阶段倒计时", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        formatClock(state.remainingSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("60 秒内基本不出液；结束后语音提示压板", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VietnameseDripPhase.DRIPPING -> {
                    Text("滴滤时间窗", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        formatClock(state.totalElapsedSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("水位剩 2/3 时压板，滴完手动点击「滴滤完成」",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                VietnameseDripPhase.COMPLETE -> {
                    Text("冲煮完成", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "总用时 ${FrenchPressRecipeFormatManager.formatDuration(state.totalElapsedSeconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                else -> {}
            }

            if (state.phase != VietnameseDripPhase.COMPLETE) {
                Spacer(modifier = Modifier.height(10.dp))
                val progress = (state.totalElapsedSeconds.toFloat() / totalMax.coerceAtLeast(1)).coerceIn(0f, 1f)
                val statusColor = when {
                    state.totalElapsedSeconds < totalMin -> MaterialTheme.colorScheme.primary
                    state.totalElapsedSeconds <= totalMax -> MaterialTheme.colorScheme.tertiary
                    else -> MaterialTheme.colorScheme.error
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(8.dp),
                    color = statusColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                val statusText = when {
                    state.totalElapsedSeconds < totalMin ->
                        "距最佳窗口还有 ${totalMin - state.totalElapsedSeconds} 秒 · 目标 $totalMin-$totalMax 秒"
                    state.totalElapsedSeconds <= totalMax ->
                        "处于最佳滴滤窗口（$totalMin-$totalMax 秒）"
                    else ->
                        "已超过建议总时长 $totalMax 秒：可放松压板或调粗研磨"
                }
                Text(
                    statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "累计用时 ${formatClock(state.totalElapsedSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VnBanner(text: String, container: androidx.compose.ui.graphics.Color, content: androidx.compose.ui.graphics.Color) {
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

private fun formatClock(seconds: Int): String {
    val m = seconds / 60
    val s = seconds % 60
    return "${m}:${s.toString().padStart(2, '0')}"
}

private fun formatWeight(value: Float): String =
    if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
