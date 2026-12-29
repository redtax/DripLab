package com.driplab.app.ui.mokapot

import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.Color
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
import com.driplab.app.domain.model.MokaPotRecipe
import java.io.File

private data class MokaPhaseInfo(val number: Int, val title: String, val desc: String)

private val mokaPhases = listOf(
    MokaPhaseInfo(1, "加热升压", "中小火 500–700W，火焰不超壶底，观察出液"),
    MokaPhaseInfo(2, "出液观察", "淡黄细流渐深；液流变粗或铺满底部立即离火"),
    MokaPhaseInfo(3, "离火降温", "壶底放湿布快速降温，终止继续萃取"),
    MokaPhaseInfo(4, "完成", "自动记录笔记，可拍照、填实际出液量")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MokaPotBrewScreen(
    viewModel: MokaPotBrewViewModel = hiltViewModel(),
    onOpenRecipeLibrary: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var cameraPath by remember { mutableStateOf<String?>(null) }
    var yieldInput by remember { mutableStateOf("") }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = cameraPath
        if (success && path != null) viewModel.onPhotoCaptured(path) else viewModel.onCameraCancelled()
    }

    val launchCamera: () -> Unit = {
        try {
            val dir = File(context.filesDir, "brew_photos").apply { mkdirs() }
            val file = File(dir, "mk_${System.currentTimeMillis()}.jpg")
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
                        text = "摩卡壶冲煮",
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
                MokaBanner(
                    text = "当前提示模式: ${state.alertMode.displayName}（${if (state.alertMode.hasSound) "有" else "无"}声音）",
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            MokaRecipeSummaryCard(recipe = state.recipe, onOpenRecipeLibrary = onOpenRecipeLibrary)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.prepPrompt.isNotEmpty()) {
                MokaBanner(
                    text = state.prepPrompt,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    content = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            MokaControlSection(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.voicePrompt.isNotEmpty()) {
                MokaBanner(
                    text = state.voicePrompt,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            MokaPhaseTrackCard(phase = state.phase)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.phase != MokaPotPhase.IDLE) {
                MokaTimerCard(state = state)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showEndConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEndConfirm() },
            title = { Text("结束冲煮") },
            text = { Text("当前摩卡壶冲煮尚未完成，结束后不会生成笔记，是否继续？") },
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
            title = { Text("实际出液量（可选）") },
            text = {
                Column {
                    val recipe = state.recipe
                    if (recipe != null) {
                        Text(
                            "目标出液 ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}ml，可填写实际出液量并更新本次笔记；跳过则保持原记录。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    OutlinedTextField(
                        value = yieldInput,
                        onValueChange = { yieldInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("实际出液量 (ml)") },
                        placeholder = { Text("如 98") },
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
private fun MokaRecipeSummaryCard(
    recipe: MokaPotRecipe?,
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
                    "${formatWeight(recipe.coffeeWeight)}g · 水温 ${recipe.waterTempMin}-${recipe.waterTempMax}°C · 目标出液 ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}ml",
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
                if (recipe.heatSource.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "热源：${recipe.heatSource}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (recipe.waterLevelNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "水位：${recipe.waterLevelNote}",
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
        }
    }
}

@Composable
private fun MokaControlSection(
    state: MokaPotBrewUiState,
    viewModel: MokaPotBrewViewModel
) {
    when (state.phase) {
        MokaPotPhase.IDLE -> {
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
        MokaPotPhase.HEATING -> {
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
                    onClick = { viewModel.startFlowing() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("开始出液", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        MokaPotPhase.FLOWING -> {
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
                    onClick = { viewModel.startCooling() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text("已离火", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        MokaPotPhase.COOLING -> {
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
                    onClick = { viewModel.finishBrewing() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("完成", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        MokaPotPhase.COMPLETE -> {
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
private fun MokaPhaseTrackCard(phase: MokaPotPhase) {
    val currentNumber = when (phase) {
        MokaPotPhase.IDLE -> 0
        MokaPotPhase.HEATING -> 1
        MokaPotPhase.FLOWING -> 2
        MokaPotPhase.COOLING -> 3
        MokaPotPhase.COMPLETE -> 4
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("摩卡壶四阶段", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            mokaPhases.forEach { item ->
                val completed = item.number < currentNumber
                val isCurrent = item.number == currentNumber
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
private fun MokaTimerCard(state: MokaPotBrewUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val phaseTitle = when (state.phase) {
                MokaPotPhase.HEATING -> "加热升压中"
                MokaPotPhase.FLOWING -> "出液观察中"
                MokaPotPhase.COOLING -> "离火降温中"
                MokaPotPhase.COMPLETE -> "冲煮完成"
                else -> ""
            }
            Text(phaseTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                formatClock(state.totalElapsedSeconds),
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                "总用时",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MokaSubTimer("加热", state.heatingSeconds, state.phase == MokaPotPhase.HEATING)
                MokaSubTimer("出液", state.flowingSeconds, state.phase == MokaPotPhase.FLOWING)
                MokaSubTimer("降温", state.coolingSeconds, state.phase == MokaPotPhase.COOLING)
            }
            if (state.phase != MokaPotPhase.COMPLETE) {
                Spacer(modifier = Modifier.height(8.dp))
                val hint = when (state.phase) {
                    MokaPotPhase.HEATING -> "60s / 120s 语音提醒检查出液"
                    MokaPotPhase.FLOWING -> "液流变粗或铺满底部立即点「已离火」"
                    MokaPotPhase.COOLING -> "壶底放湿布降温，完成后点「完成」"
                    else -> ""
                }
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            } else {
                state.recipe?.let { recipe ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "目标出液 ${recipe.targetYieldMinMl}-${recipe.targetYieldMaxMl}ml · 总用时 ${FrenchPressRecipeFormatManager.formatDuration(state.totalElapsedSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun MokaSubTimer(label: String, seconds: Int, active: Boolean) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            formatClock(seconds),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MokaBanner(text: String, container: Color, content: Color) {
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
