package com.driplab.app.ui.portable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.driplab.app.core.photo.NotePhotoUtils
import com.driplab.app.ui.components.NoteDateField
import com.driplab.app.ui.components.NoteEditFormCard
import com.driplab.app.ui.components.NoteFloatField
import com.driplab.app.ui.components.NoteIntField
import com.driplab.app.ui.components.NoteNullableIntField
import com.driplab.app.ui.components.NotePhotoSection
import com.driplab.app.ui.components.NoteRatingRow
import com.driplab.app.ui.components.NoteSensorySlider
import com.driplab.app.ui.components.NoteTextField
import com.driplab.app.ui.components.rememberNoteCameraLauncher

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortableCoffeeNoteEditScreen(
    noteId: Long,
    viewModel: PortableCoffeeNoteEditViewModel = hiltViewModel(),
    onBack: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()
    val note = state.note
    val launchCamera = rememberNoteCameraLauncher("pc_note") { path -> viewModel.addPhoto(path) }

    LaunchedEffect(noteId) { viewModel.loadNote(noteId) }
    LaunchedEffect(state.isSaved) { if (state.isSaved) onBack() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("编辑便携咖啡机笔记") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.save() }) {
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
        if (note == null) {
            if (!state.isLoading) {
                Text("笔记不存在", modifier = Modifier.fillMaxSize().padding(padding), textAlign = TextAlign.Center)
            }
        } else {
            val photos = NotePhotoUtils.parsePhotoPaths(note.photoPath, note.photoPaths)
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    NoteEditFormCard("基础与配方参数") {
                        NoteTextField("配方名称", note.recipeName, viewModel::updateRecipeName)
                        NoteFloatField("咖啡粉量(g)", note.coffeeWeight, viewModel::updateCoffeeWeight)
                        NoteTextField("研磨度", note.grindSize, viewModel::updateGrindSize)
                        Row(modifier = Modifier.fillMaxWidth()) {
                            NoteIntField("水温下限(°C)", note.waterTempMin, viewModel::updateWaterTempMin, Modifier.weight(1f))
                            Spacer(modifier = Modifier.fillMaxWidth(0.03f))
                            NoteIntField("水温上限(°C)", note.waterTempMax, viewModel::updateWaterTempMax, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            NoteIntField("加水量(ml)", note.waterMl, viewModel::updateWaterMl, Modifier.weight(1f))
                            Spacer(modifier = Modifier.fillMaxWidth(0.03f))
                            NoteIntField("总用时(秒)", note.totalSeconds, viewModel::updateTotalSeconds, Modifier.weight(1f))
                        }
                        Row(modifier = Modifier.fillMaxWidth()) {
                            NoteIntField("目标浓缩下限(g)", note.targetYieldMinG, viewModel::updateTargetYieldMinG, Modifier.weight(1f))
                            Spacer(modifier = Modifier.fillMaxWidth(0.03f))
                            NoteIntField("目标浓缩上限(g)", note.targetYieldMaxG, viewModel::updateTargetYieldMaxG, Modifier.weight(1f))
                        }
                        NoteDateField(note.brewDate, viewModel::updateBrewDate)
                    }
                }
                item {
                    NoteEditFormCard("冲煮参数") {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            NoteIntField("萃取(秒)", note.extractionSeconds, viewModel::updateExtractionSeconds, Modifier.weight(1f))
                            Spacer(modifier = Modifier.fillMaxWidth(0.03f))
                            NoteNullableIntField("实际浓缩(g)", note.actualYieldG, viewModel::updateActualYieldG, Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("30 秒自动停止（关闭表示提前停止）", style = MaterialTheme.typography.bodySmall)
                            Switch(
                                checked = note.autoStopped,
                                onCheckedChange = { viewModel.updateAutoStopped(it) }
                            )
                        }
                    }
                }
                item {
                    NoteEditFormCard("豆仓咖啡豆") {
                        NoteTextField("品牌", note.beanBrand, viewModel::updateBeanBrand)
                        NoteTextField("豆种/型号/俗名", note.beanSpecies, viewModel::updateBeanSpecies)
                        NoteTextField("烘焙度", note.beanRoastLevel, viewModel::updateBeanRoastLevel)
                        NoteTextField("处理法", note.beanProcessMethod, viewModel::updateBeanProcessMethod)
                    }
                }
                item {
                    NoteEditFormCard("品鉴") {
                        NoteRatingRow(note.rating, viewModel::updateRating)
                        NoteSensorySlider("酸度", note.acidity, viewModel::updateAcidity)
                        NoteSensorySlider("甜度", note.sweetness, viewModel::updateSweetness)
                        NoteSensorySlider("苦度", note.bitterness, viewModel::updateBitterness)
                        NoteSensorySlider("醇厚度", note.body, viewModel::updateBody)
                        NoteTextField("评价", note.review, viewModel::updateReview, singleLine = false, minLines = 2)
                        NoteTextField("备注", note.notes, viewModel::updateNotes, singleLine = false, minLines = 2)
                    }
                }
                item {
                    NotePhotoSection(photos, onAddPhoto = launchCamera, onRemovePhoto = { viewModel.removePhoto(it) })
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}
