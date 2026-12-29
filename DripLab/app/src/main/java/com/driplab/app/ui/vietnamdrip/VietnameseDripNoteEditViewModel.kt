package com.driplab.app.ui.vietnamdrip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.core.photo.NotePhotoUtils
import com.driplab.app.domain.model.VietnameseDripNote
import com.driplab.app.domain.repository.VietnameseDripNoteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class VietnameseDripNoteEditState(
    val note: VietnameseDripNote? = null,
    val isLoading: Boolean = true,
    val isSaved: Boolean = false
)

@HiltViewModel
class VietnameseDripNoteEditViewModel @Inject constructor(
    private val repository: VietnameseDripNoteRepository
) : ViewModel() {

    private val _state = MutableStateFlow(VietnameseDripNoteEditState())
    val state: StateFlow<VietnameseDripNoteEditState> = _state.asStateFlow()

    fun loadNote(noteId: Long) {
        viewModelScope.launch {
            val note = repository.getNoteById(noteId)
            _state.value = VietnameseDripNoteEditState(note = note, isLoading = false)
        }
    }

    private fun update(transform: (VietnameseDripNote) -> VietnameseDripNote) {
        val note = _state.value.note ?: return
        _state.value = _state.value.copy(note = transform(note))
    }

    fun updateRecipeName(v: String) = update { it.copy(recipeName = v) }
    fun updateStyle(v: String) = update { it.copy(style = v) }
    fun updateCoffeeWeight(v: Float) = update { it.copy(coffeeWeight = v) }
    fun updateTotalWaterGrams(v: Int) = update { it.copy(totalWaterGrams = v) }
    fun updateCondensedMilkGrams(v: Int) = update { it.copy(condensedMilkGrams = v) }
    fun updateGrindSize(v: String) = update { it.copy(grindSize = v) }
    fun updateActualBloomSeconds(v: Int) = update { it.copy(actualBloomSeconds = v) }
    fun updateActualFillSeconds(v: Int) = update { it.copy(actualFillSeconds = v) }
    fun updateTotalSeconds(v: Int) = update { it.copy(totalSeconds = v) }
    fun updateActualYieldMl(v: Int?) = update { it.copy(actualYieldMl = v) }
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
