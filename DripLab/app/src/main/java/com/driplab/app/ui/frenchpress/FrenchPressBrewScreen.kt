package com.driplab.app.ui.frenchpress

import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager
import com.driplab.app.domain.model.AlertMode
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrenchPressBrewScreen(
    viewModel: FrenchPressBrewViewModel = hiltViewModel(),
    onOpenRecipeLibrary: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var cameraPath by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val path = cameraPath
        if (success && path != null) {
            viewModel.onPhotoCaptured(path)
        } else {
            viewModel.onCameraCancelled()
        }
    }

    val launchCamera: () -> Unit = {
        try {
            val dir = File(context.filesDir, "brew_photos").apply { mkdirs() }
            val file = File(dir, "fp_${System.currentTimeMillis()}.jpg")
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "法压壶冲煮",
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
                AlertModeBanner(state.alertMode)
                Spacer(modifier = Modifier.height(8.dp))
            }

            RecipeSummaryCard(recipeName = state.recipe?.name ?: "未选择配方", recipe = state.recipe, onOpenRecipeLibrary = onOpenRecipeLibrary)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.prepPrompt.isNotEmpty()) {
                PromptBanner(state.prepPrompt)
                Spacer(modifier = Modifier.height(8.dp))
            }

            FrenchPressControlSection(state = state, viewModel = viewModel)
            Spacer(modifier = Modifier.height(12.dp))

            if (state.voicePrompt.isNotEmpty()) {
                PromptBanner(state.voicePrompt)
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (state.phase != FrenchPressPhase.IDLE) {
                TimerPanel(state)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showEndConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissEndConfirm() },
            title = { Text("结束冲煮") },
            text = { Text("当前法压壶冲煮尚未完成，结束后不会生成笔记，是否继续？") },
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
}

@Composable
private fun RecipeSummaryCard(
    recipeName: String,
    recipe: com.driplab.app.domain.model.FrenchPressRecipe?,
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
                    recipeName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onOpenRecipeLibrary) { Text("切换配方") }
            }
            if (recipe != null) {
                Text(
                    "${formatWeight(recipe.coffeeWeight)}g · ${recipe.waterRatio}（${recipe.totalWater}ml） · ${recipe.waterTemperature}°C",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "注水 ${FrenchPressRecipeFormatManager.formatDuration(recipe.pourSeconds)} · 浸泡 ${FrenchPressRecipeFormatManager.formatDuration(recipe.steepSeconds)} · 下压参考 ${FrenchPressRecipeFormatManager.formatDuration(recipe.pressSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                if (recipe.grindSize.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "研磨度：${recipe.grindSize}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun FrenchPressControlSection(
    state: FrenchPressBrewUiState,
    viewModel: FrenchPressBrewViewModel
) {
    when (state.phase) {
        FrenchPressPhase.IDLE -> {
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
        FrenchPressPhase.POURING, FrenchPressPhase.STEEPING -> {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.pauseOrResume() },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(if (state.isPaused) "继续" else "暂停")
                }
                if (state.phase == FrenchPressPhase.STEEPING) {
                    OutlinedButton(
                        onClick = { viewModel.skipSteep() },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("下一阶段")
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.requestEnd() },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("结束操作", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        FrenchPressPhase.PRESSING -> {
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
                    onClick = { viewModel.finishPour() },
                    modifier = Modifier.weight(2f).height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("倒出完成", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        FrenchPressPhase.COMPLETE -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    if (state.noteSaved) "冲煮完成，已生成笔记" else "冲煮完成，正在保存笔记…",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { viewModel.resetCompleted() }) {
                    Text("再来一次")
                }
            }
        }
    }
}

@Composable
private fun TimerPanel(state: FrenchPressBrewUiState) {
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
                FrenchPressPhase.POURING -> {
                    Text("注水阶段", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        formatClock(state.remainingSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("注水完成后语音提示搅拌，并自动开始浸泡计时", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                FrenchPressPhase.STEEPING -> {
                    Text("静置浸泡", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        formatClock(state.remainingSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("盖上壶盖，不要下压", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FrenchPressPhase.PRESSING -> {
                    Text("缓慢下压并倒出", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        formatClock(state.pressElapsedSeconds),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("压萃正计时", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FrenchPressPhase.COMPLETE -> {
                    Text("已完成", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "总用时 ${FrenchPressRecipeFormatManager.formatDuration(state.totalElapsedSeconds)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "实际浸泡 ${FrenchPressRecipeFormatManager.formatDuration(state.steepElapsedSeconds)} · 压萃 ${FrenchPressRecipeFormatManager.formatDuration(state.pressElapsedSeconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {}
            }
            if (state.isPaused && state.phase != FrenchPressPhase.COMPLETE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text("已暂停", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (state.totalElapsedSeconds > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "累计用时 ${formatClock(state.totalElapsedSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PromptBanner(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Notifications, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun AlertModeBanner(alertMode: AlertMode) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Notifications, contentDescription = null,
                tint = MaterialTheme.colorScheme.onTertiaryContainer)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "当前提示模式: ${alertMode.displayName}（${if (alertMode.hasSound) "有" else "无"}声音）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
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
