package com.driplab.app.ui.portable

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortableCoffeeRecipeEditScreen(
    recipeId: Long = 0,
    importedJson: String? = null,
    viewModel: PortableCoffeeRecipeEditViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(recipeId) { if (recipeId > 0) viewModel.loadRecipe(recipeId) }
    LaunchedEffect(importedJson) { if (!importedJson.isNullOrBlank()) viewModel.loadImportedRecipe(importedJson) }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(if (state.isEditing) "编辑便携咖啡机配方" else "新建便携咖啡机配方") },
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
            val r = state.recipe
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    FormCard("基础信息") {
                        Field("配方名称", r.name, viewModel::updateName)
                        Field("器具", r.equipment, viewModel::updateEquipment)
                        Field("建议用豆（可选）", r.beanSuggestion, viewModel::updateBeanSuggestion)
                        Field("烘焙度（可选）", r.roastLevel, viewModel::updateRoastLevel)
                        Field("风味标签（可选）", r.flavorTags, viewModel::updateFlavorTags)
                    }
                }
                item {
                    FormCard("粉量与浓缩") {
                        NumberField("咖啡粉量(g)", r.coffeeWeight, { viewModel.updateCoffeeWeight(it) })
                        Row(modifier = Modifier.fillMaxWidth()) {
                            IntField("目标浓缩下限(g)", r.targetYieldMinG, viewModel::updateYieldMin, Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            IntField("目标浓缩上限(g)", r.targetYieldMaxG, viewModel::updateYieldMax, Modifier.weight(1f))
                        }
                        Field("研磨度", r.grindSize, viewModel::updateGrindSize)
                    }
                }
                item {
                    FormCard("水温与萃取") {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            IntField("水温下限(°C)", r.waterTempMin, viewModel::updateWaterTempMin, Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            IntField("水温上限(°C)", r.waterTempMax, viewModel::updateWaterTempMax, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            IntField("加水量(ml)", r.waterMl, viewModel::updateWaterMl, Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            IntField("自动停止(秒)", r.autoStopSeconds, viewModel::updateAutoStopSeconds, Modifier.weight(1f))
                        }
                    }
                }
                item {
                    FormCard("准备阶段") {
                        Field("准备提示（可选）", r.preparation, viewModel::updatePreparation)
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

@Composable
private fun FormCard(title: String, content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true
    )
}

@Composable
private fun IntField(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = if (value > 0) value.toString() else "",
        onValueChange = { onChange(it.toIntOrNull() ?: 0) },
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun NumberField(
    label: String,
    value: Float,
    onChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = if (value > 0f) {
            if (value == value.toInt().toFloat()) value.toInt().toString() else value.toString()
        } else "",
        onValueChange = { onChange(it.toFloatOrNull() ?: 0f) },
        label = { Text(label) },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}
