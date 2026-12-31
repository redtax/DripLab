package com.driplab.app.ui.pourover

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.timer.BrewState
import com.driplab.app.domain.model.AlertMode
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewPhase
import com.driplab.app.domain.model.Recipe
import kotlinx.coroutines.delay
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PourOverScreen(viewModel: PourOverViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val methodName = methodDisplayName(state.currentMethod)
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
            val file = File(dir, "po_${System.currentTimeMillis()}.jpg")
            cameraPath = file.absolutePath
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            Toast.makeText(context, "无法打开相机", Toast.LENGTH_SHORT).show()
            viewModel.onCameraCancelled()
        }
    }

    LaunchedEffect(state.prepToastMessage) {
        state.prepToastMessage?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearPrepToastMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = methodName,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (state.alertMode != AlertMode.STANDARD) {
                AlertModeBanner(state.alertMode)
                Spacer(modifier = Modifier.height(8.dp))
            }

            BrewControlSection(state, viewModel)

            if (state.prepPrompt.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                VoicePromptBanner(state.prepPrompt)
            }

            Spacer(modifier = Modifier.height(8.dp))

            BrewingTimerSection(state)

            Spacer(modifier = Modifier.height(8.dp))

            if (state.voicePrompt.isNotEmpty() && state.brewState.isRunning) {
                VoicePromptBanner(state.voicePrompt)
                Spacer(modifier = Modifier.height(8.dp))
            }

            CoffeeAndWaterSection(state, viewModel)

            Spacer(modifier = Modifier.height(12.dp))

            RecipeSelectorSection(state, viewModel)

            Spacer(modifier = Modifier.height(12.dp))

            RatioSection(state, viewModel)

            Spacer(modifier = Modifier.height(12.dp))

            TemperatureSection(state, viewModel)

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (state.showRecipeConfirmDialog && state.pendingRecipe != null) {
        RecipeConfirmDialog(
            recipe = state.pendingRecipe!!,
            onConfirm = { viewModel.confirmPendingRecipe() },
            onDismiss = { viewModel.dismissRecipeConfirmDialog() }
        )
    }

    if (state.showBeanPicker) {
        com.driplab.app.ui.components.BeanSelectionDialog(
            beans = state.beans,
            selectedBeanId = state.selectedBean?.id,
            requiredGrams = state.coffeeWeight,
            onConfirm = { bean -> viewModel.confirmBeanSelection(bean) },
            onDismiss = { viewModel.dismissBeanPicker() }
        )
    }

    if (state.showSaveConfirm) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissSaveConfirm() },
            title = { Text("结束本次冲煮") },
            text = { Text("当前不在最后阶段，是否保存本次冲煮记录？") },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmSaveAndFinish() }) { Text("保存记录") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.discardAndStop() }) { Text("不保存") }
                    TextButton(onClick = { viewModel.dismissSaveConfirm() }) { Text("取消") }
                }
            }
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
private fun BrewControlSection(
    state: PourOverUiState,
    viewModel: PourOverViewModel
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.warmupRemaining > 0) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "准备 · 检查并倒掉热壶底水",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.warmupRemaining} 秒后开始闷蒸",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.stopBrewing() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("结束操作", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (state.brewState.currentPhase == BrewPhase.IDLE && !state.brewState.isComplete) {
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

        if (state.brewState.isRunning || state.brewState.isPaused) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.brewState.isRunning && !state.brewState.isPaused) {
                    Button(
                        onClick = { viewModel.pauseBrewing() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("本段延时", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Button(
                        onClick = { viewModel.resumeBrewing() },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Text("下一段", style = MaterialTheme.typography.titleMedium)
                    }
                }
                Button(
                    onClick = { viewModel.stopBrewing() },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("结束操作", style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        if (state.brewState.currentPhase == BrewPhase.COMPLETE) {
            Button(
                onClick = { viewModel.stopBrewing() },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("计时结束", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun BrewingTimerSection(
    state: PourOverUiState
) {
    val bs = state.brewState
    val isActive = bs.isRunning || bs.isPaused

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = state.selectedRecipe?.name ?: "计时区",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularClock(
                    value = if (bs.elapsedSeconds > 0) formatFriendlyTime(bs.elapsedSeconds) else "0秒",
                    label = "总用时",
                    isActive = isActive,
                    accentColor = MaterialTheme.colorScheme.onSurface
                )
                CircularClock(
                    value = if (isActive) formatFriendlyTime(bs.stepRemainingSeconds) else "--",
                    label = "本段倒计时",
                    isActive = isActive,
                    accentColor = MaterialTheme.colorScheme.primary
                )
            }

            if (isActive) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stepDisplayName(bs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${bs.currentStepTargetWater}ml",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "本段注水量",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${bs.targetWater}ml",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "需注水到",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (bs.currentPhase == BrewPhase.IDLE && !bs.isComplete) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "准备冲煮",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "设定参数，点击上方开始按钮",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (bs.currentPhase == BrewPhase.COMPLETE) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "冲煮完成！总用时: ${formatFriendlyTime(bs.elapsedSeconds)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (state.noteAutoSaved) "笔记已自动保存" else "请选择是否拍照记录本次冲煮",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CircularClock(
    value: String,
    label: String,
    isActive: Boolean,
    accentColor: Color
) {
    val bgColor = if (isActive) {
        accentColor.copy(alpha = 0.08f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    }
    val borderColor = if (isActive) {
        accentColor.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Box(
        modifier = Modifier
            .size(130.dp)
            .background(bgColor, CircleShape)
            .border(2.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                fontSize = if (value.length >= 6) 18.sp else 24.sp,
                fontWeight = FontWeight.Bold,
                color = if (isActive) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun VoicePromptBanner(prompt: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "\uD83D\uDD0A", fontSize = 20.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = prompt,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CoffeeAndWaterSection(
    state: PourOverUiState,
    viewModel: PourOverViewModel
) {
    Row(
        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Card(
            modifier = Modifier.weight(3f).fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().fillMaxHeight().padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${"%.1f".format(java.util.Locale.getDefault(), state.coffeeWeight)}g",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "咖啡粉",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            var isHeldUp by remember { mutableStateOf(false) }
            var isHeldDown by remember { mutableStateOf(false) }

            LaunchedEffect(isHeldUp) {
                if (isHeldUp) {
                    viewModel.adjustCoffeeUpFast()
                    while (isHeldUp) {
                        delay(120)
                        if (isHeldUp) {
                            viewModel.adjustCoffeeUpFast()
                        }
                    }
                }
            }

            LaunchedEffect(isHeldDown) {
                if (isHeldDown) {
                    viewModel.adjustCoffeeDownFast()
                    while (isHeldDown) {
                        delay(120)
                        if (isHeldDown) {
                            viewModel.adjustCoffeeDownFast()
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { viewModel.adjustCoffeeUp() },
                                onLongPress = { isHeldUp = true },
                                onPress = {
                                    isHeldUp = false
                                    try { awaitRelease() } finally { isHeldUp = false }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowUp,
                        contentDescription = "增加",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            CircleShape
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { viewModel.adjustCoffeeDown() },
                                onLongPress = { isHeldDown = true },
                                onPress = {
                                    isHeldDown = false
                                    try { awaitRelease() } finally { isHeldDown = false }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.KeyboardArrowDown,
                        contentDescription = "减少",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.weight(3f).fillMaxHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "${state.waterAmount.toInt()}ml",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "总注水量",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = state.ratioLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "粉水比",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RatioSection(
    state: PourOverUiState,
    viewModel: PourOverViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("粉水比预设", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.ratioPresets.forEachIndexed { index, preset ->
                    FilledTonalButton(
                        onClick = { viewModel.selectRatioPreset(index) },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (state.selectedRatioPreset == index && index < state.ratioPresets.size - 1) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Text(preset.label, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }

            if (state.selectedRatioPreset == state.ratioPresets.size - 1) {
                Spacer(modifier = Modifier.height(12.dp))
                var customRatio by remember(state.customRatio) { mutableFloatStateOf(state.customRatio) }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("自定义比例: 1:", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.width(8.dp))
                    Slider(
                        value = customRatio,
                        onValueChange = { customRatio = it },
                        onValueChangeFinished = { viewModel.updateCustomRatio(customRatio) },
                        valueRange = 10f..25f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                    Text("${customRatio.toInt()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TemperatureSection(
    state: PourOverUiState,
    viewModel: PourOverViewModel
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier.weight(7f).fillMaxHeight().padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.temperature}°C",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "水温",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "建议: ${state.suggestedTemp}°C",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                CircleShape
                            )
                            .clickable { viewModel.adjustTempUp() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowUp,
                            contentDescription = "升温",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                CircleShape
                            )
                            .clickable { viewModel.adjustTempDown() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.KeyboardArrowDown,
                            contentDescription = "降温",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecipeSelectorSection(
    state: PourOverUiState,
    viewModel: PourOverViewModel
) {
    Card(
        modifier = Modifier.wrapContentWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.wrapContentWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("冲煮配方", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Box {
                    Row(
                        modifier = Modifier.clickable { viewModel.toggleRecipeDropdown() }.padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.selectedRecipe?.name ?: "请选择配方",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(
                        expanded = state.showRecipeDropdown,
                        onDismissRequest = { viewModel.toggleRecipeDropdown() }
                    ) {
                        state.allPourOverRecipes.forEach { recipe ->
                            DropdownMenuItem(
                                text = { Text(recipe.name) },
                                onClick = { viewModel.showRecipeConfirmDialog(recipe) }
                            )
                        }
                        if (state.allPourOverRecipes.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("暂无配方") },
                                onClick = { viewModel.toggleRecipeDropdown() }
                            )
                        }
                    }
                }
            }

            state.selectedRecipe?.let { recipe ->
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.wrapContentWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TagChip("${recipe.coffeeWeight}g")
                    TagChip(recipe.waterRatio)
                    TagChip("${recipe.temperature}°C")
                }
                Spacer(modifier = Modifier.height(8.dp))
                recipe.steps.forEach { step ->
                    val tempSuffix = if (step.temperature > 0) ", ${step.temperature}°C" else ""
                    Text(
                        text = "${step.sequence}. ${step.instruction} (${formatFriendlyTime(step.duration)}, ${step.targetWater}ml$tempSuffix)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TagChip(label: String) {
    Box(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun RecipeConfirmDialog(
    recipe: Recipe,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择冲煮配方") },
        text = {
            Column {
                Text("是否将「${recipe.name}」设置为当前冲煮配方？")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "粉量: ${recipe.coffeeWeight}g | 比例: ${recipe.waterRatio} | 水温: ${recipe.temperature}°C",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("确认") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        }
    )
}

private fun methodDisplayName(method: BrewMethod): String = when (method) {
    BrewMethod.POUR_OVER -> "手冲咖啡"
    BrewMethod.FRENCH_PRESS -> "法压壶"
    BrewMethod.AERO_PRESS -> "爱乐压"
    BrewMethod.IMMERSION -> "浸泡"
    BrewMethod.ESPRESSO -> "意式浓缩"
    BrewMethod.MOKA_POT -> "摩卡壶"
    BrewMethod.COLD_BREW -> "冷萃"
    BrewMethod.SIPHON -> "虹吸壶"
    BrewMethod.VIETNAM_DRIP -> "越南滴滤"
    BrewMethod.PORTABLE_COFFEE -> "便携咖啡机"
}

private fun stepDisplayName(bs: BrewState): String {
    return when (bs.currentPhase) {
        BrewPhase.BLOOM -> "闷蒸"
        BrewPhase.POUR -> {
            val pourCount = bs.steps.take(bs.currentStepIndex + 1).count { it.phase == BrewPhase.POUR }
            "第${pourCount}段注水"
        }
        BrewPhase.WAIT -> "等待滴滤"
        BrewPhase.STEEP -> "浸泡"
        BrewPhase.PRESS -> "压滤"
        BrewPhase.IDLE -> "准备开始"
        BrewPhase.COMPLETE -> "完成"
    }
}

private fun formatFriendlyTime(totalSeconds: Int): String =
    com.driplab.app.core.recipe.RecipeFormatManager.formatFriendlyDuration(totalSeconds)

@Composable
private fun AlertModeBanner(alertMode: AlertMode) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.tertiary
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "当前提示模式: ${alertMode.displayName}（${if (alertMode.hasSound) "有" else "无"}声音）",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}