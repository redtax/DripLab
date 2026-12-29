package com.driplab.app.ui.frenchpress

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.recipe.FrenchPressRecipeFormatManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrenchPressRecipeEditScreen(
    recipeId: Long = 0,
    importedJson: String? = null,
    viewModel: FrenchPressRecipeEditViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(recipeId) {
        if (recipeId > 0) viewModel.loadRecipe(recipeId)
    }
    LaunchedEffect(importedJson) {
        if (!importedJson.isNullOrBlank()) viewModel.loadImportedRecipe(importedJson)
    }
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.isEditing) "编辑法压壶配方" else "新建法压壶配方") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.saveRecipe() }) {
                        Icon(Icons.Default.Save, contentDescription = "保存",
                            tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        if (state.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.fillMaxSize().padding(padding),
                color = MaterialTheme.colorScheme.primary
            )
        } else {
            val recipe = state.recipe
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("基础参数", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = recipe.name,
                                onValueChange = { viewModel.updateName(it) },
                                label = { Text("配方名称") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = if (recipe.coffeeWeight > 0f) recipe.coffeeWeight.toInt().toString() else "",
                                    onValueChange = { viewModel.updateCoffeeWeight(it.toFloatOrNull() ?: 0f) },
                                    label = { Text("咖啡粉量(g)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedTextField(
                                    value = recipe.waterRatio,
                                    onValueChange = { viewModel.updateWaterRatio(it) },
                                    label = { Text("粉水比") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    placeholder = { Text("1:16") }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "总水量约 ${recipe.totalWater}ml",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = if (recipe.waterTemperature > 0) recipe.waterTemperature.toString() else "",
                                onValueChange = { viewModel.updateWaterTemperature(it.toIntOrNull() ?: 0) },
                                label = { Text("水温(°C，推荐 90–95)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = recipe.grindSize,
                                onValueChange = { viewModel.updateGrindSize(it) },
                                label = { Text("研磨度") },
                                placeholder = { Text("如 粗研磨（粗海盐/砂糖粗细 / C40 #30-32）") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = recipe.equipment,
                                onValueChange = { viewModel.updateEquipment(it) },
                                label = { Text("器具（可选）") },
                                placeholder = { Text("如 法压壶 350ml") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("时间参数", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = if (recipe.pourSeconds > 0) recipe.pourSeconds.toString() else "",
                                    onValueChange = { viewModel.updatePourSeconds(it.toIntOrNull() ?: 0) },
                                    label = { Text("注水时长(秒)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedTextField(
                                    value = if (recipe.steepSeconds > 0) recipe.steepSeconds.toString() else "",
                                    onValueChange = { viewModel.updateSteepSeconds(it.toIntOrNull() ?: 0) },
                                    label = { Text("浸泡时长(秒)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = if (recipe.pressSeconds > 0) recipe.pressSeconds.toString() else "",
                                onValueChange = { viewModel.updatePressSeconds(it.toIntOrNull() ?: 0) },
                                label = { Text("建议下压时长(秒，仅作提示)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "注水 ${FrenchPressRecipeFormatManager.formatDuration(recipe.pourSeconds)} · 浸泡 ${FrenchPressRecipeFormatManager.formatDuration(recipe.steepSeconds)} · 下压参考 ${FrenchPressRecipeFormatManager.formatDuration(recipe.pressSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("准备与补充", fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.titleSmall)
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = recipe.preparation,
                                onValueChange = { viewModel.updatePreparation(it) },
                                label = { Text("准备阶段提示（可选）") },
                                placeholder = { Text("如 温壶、称粉、烧水") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = recipe.beanSuggestion,
                                onValueChange = { viewModel.updateBeanSuggestion(it) },
                                label = { Text("建议用豆（可选）") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = recipe.roastLevel,
                                onValueChange = { viewModel.updateRoastLevel(it) },
                                label = { Text("烘焙度（可选）") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedTextField(
                                value = recipe.flavorTags,
                                onValueChange = { viewModel.updateFlavorTags(it) },
                                label = { Text("风味标签（可选）") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }

    if (state.errors.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { viewModel.clearErrors() },
            title = { Text("请检查输入") },
            text = {
                Column {
                    state.errors.forEach { error ->
                        Text("• $error",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.clearErrors() }) { Text("确定") }
            }
        )
    }
}
