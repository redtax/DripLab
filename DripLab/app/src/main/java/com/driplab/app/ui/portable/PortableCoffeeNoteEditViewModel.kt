package com.driplab.app.ui.portable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.photo.NotePhotoUtils
import com.driplab.app.domain.model.PortableCoffeeNote
import com.driplab.app.domain.repository.PortableCoffeeNoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class PortableCoffeeNoteEditState(
    val note: PortableCoffeeNote? = null,
    val isLoading: Boolean = true,
    val isSaved: Boolean = false
)

@HiltViewModel
class PortableCoffeeNoteEditViewModel @Inject constructor(
    private val repository: PortableCoffeeNoteRepository
) : ViewModel() {

    private val _state = MutableStateFlow(PortableCoffeeNoteEditState())
    val state: StateFlow<PortableCoffeeNoteEditState> = _state.asStateFlow()

    fun loadNote(noteId: Long) {
        viewModelScope.launch {
            val note = repository.getNoteById(noteId)
            _state.value = PortableCoffeeNoteEditState(note = note, isLoading = false)
        }
    }

    private fun update(transform: (PortableCoffeeNote) -> PortableCoffeeNote) {
        val note = _state.value.note ?: return
        _state.value = _state.value.copy(note = transform(note))
    }

    fun updateRecipeName(v: String) = update { it.copy(recipeName = v) }
    fun updateCoffeeWeight(v: Float) = update { it.copy(coffeeWeight = v) }
    fun updateGrindSize(v: String) = update { it.copy(grindSize = v) }
    fun updateWaterTempMin(v: Int) = update { it.copy(waterTempMin = v) }
    fun updateWaterTempMax(v: Int) = update { it.copy(waterTempMax = v) }
    fun updateWaterMl(v: Int) = update { it.copy(waterMl = v) }
    fun updateTargetYieldMinG(v: Int) = update { it.copy(targetYieldMinG = v) }
    fun updateTargetYieldMaxG(v: Int) = update { it.copy(targetYieldMaxG = v) }
    fun updateActualYieldG(v: Int?) = update { it.copy(actualYieldG = v) }
    fun updateExtractionSeconds(v: Int) = update { it.copy(extractionSeconds = v) }
    fun updateAutoStopped(v: Boolean) = update { it.copy(autoStopped = v) }
    fun updateTotalSeconds(v: Int) = update { it.copy(totalSeconds = v) }
    fun updateBrewDate(v: Long) = update { it.copy(brewDate = v) }
    fun updateRating(v: Int) = update { it.copy(rating = v) }
    fun updateAcidity(v: Int?) = update { it.copy(acidity = v) }
    fun updateSweetness(v: Int?) = update { it.copy(sweetness = v) }
    fun updateBitterness(v: Int?) = update { it.copy(bitterness = v) }
    fun updateBody(v: Int?) = update { it.copy(body = v) }
    fun updateReview(v: String) = update { it.copy(review = v) }
    fun updateNotes(v: String) = update { it.copy(notes = v) }
    fun updateBeanBrand(v: String) = update { it.copy(beanBrand = v) }
    fun updateBeanSpecies(v: String) = update { it.copy(beanSpecies = v) }
    fun updateBeanRoastLevel(v: String) = update { it.copy(beanRoastLevel = v) }
    fun updateBeanProcessMethod(v: String) = update { it.copy(beanProcessMethod = v) }

    fun addPhoto(path: String) {
        val note = _state.value.note ?: return
        val current = NotePhotoUtils.parsePhotoPaths(note.photoPath, note.photoPaths)
        if (current.size >= NotePhotoUtils.MAX_PHOTOS) {
            File(path).delete()
            return
        }
        val updated = current + path
        update {
            it.copy(
                photoPath = NotePhotoUtils.primaryPhotoPath(updated),
                photoPaths = NotePhotoUtils.encodePhotoPaths(updated)
            )
        }
    }

    fun removePhoto(path: String) {
        val note = _state.value.note ?: return
        val updated = NotePhotoUtils.parsePhotoPaths(note.photoPath, note.photoPaths).filter { it != path }
        runCatching { File(path).delete() }
        update {
            it.copy(
                photoPath = NotePhotoUtils.primaryPhotoPath(updated),
                photoPaths = NotePhotoUtils.encodePhotoPaths(updated)
            )
        }
    }

    fun save() {
        val note = _state.value.note ?: return
        viewModelScope.launch {
            repository.updateNote(note)
            _state.value = _state.value.copy(isSaved = true)
        }
    }
}
