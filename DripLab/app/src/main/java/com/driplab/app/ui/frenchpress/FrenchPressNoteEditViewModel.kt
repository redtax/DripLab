package com.driplab.app.ui.frenchpress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.repository.FrenchPressNoteRepositoryImpl
import com.driplab.app.domain.model.FrenchPressNote
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class FrenchPressNoteEditState(
    val note: FrenchPressNote? = null,
    val isLoading: Boolean = true,
    val isSaved: Boolean = false
)

@HiltViewModel
class FrenchPressNoteEditViewModel @Inject constructor(
    private val repository: FrenchPressNoteRepositoryImpl
) : ViewModel() {

    private val _state = MutableStateFlow(FrenchPressNoteEditState())
    val state: StateFlow<FrenchPressNoteEditState> = _state.asStateFlow()

    fun loadNote(noteId: Long) {
        viewModelScope.launch {
            val note = repository.getNoteById(noteId)
            _state.value = FrenchPressNoteEditState(note = note, isLoading = false)
        }
    }

    private fun update(transform: (FrenchPressNote) -> FrenchPressNote) {
        val note = _state.value.note ?: return
        _state.value = _state.value.copy(note = transform(note))
    }

    fun updateRating(value: Int) = update { it.copy(rating = value) }
    fun updateAcidity(value: Int?) = update { it.copy(acidity = value) }
    fun updateSweetness(value: Int?) = update { it.copy(sweetness = value) }
    fun updateBitterness(value: Int?) = update { it.copy(bitterness = value) }
    fun updateBody(value: Int?) = update { it.copy(body = value) }
    fun updateReview(value: String) = update { it.copy(review = value) }
    fun updateNotes(value: String) = update { it.copy(notes = value) }

    fun updatePhotoPath(path: String) {
        val old = _state.value.note?.photoPath
        if (!old.isNullOrBlank() && old != path) File(old).delete()
        update { it.copy(photoPath = path) }
    }

    fun removePhoto() {
        val old = _state.value.note?.photoPath
        if (!old.isNullOrBlank()) File(old).delete()
        update { it.copy(photoPath = "") }
    }

    fun save() {
        val note = _state.value.note ?: return
        viewModelScope.launch {
            repository.updateNote(note)
            _state.value = _state.value.copy(isSaved = true)
        }
    }
}
