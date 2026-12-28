package com.driplab.app.ui.portable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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

    fun updateRating(v: Int) = update { it.copy(rating = v) }
    fun updateAcidity(v: Int?) = update { it.copy(acidity = v) }
    fun updateSweetness(v: Int?) = update { it.copy(sweetness = v) }
    fun updateBitterness(v: Int?) = update { it.copy(bitterness = v) }
    fun updateBody(v: Int?) = update { it.copy(body = v) }
    fun updateReview(v: String) = update { it.copy(review = v) }
    fun updateNotes(v: String) = update { it.copy(notes = v) }

    fun updatePhoto(newPath: String) {
        val old = _state.value.note?.photoPath.orEmpty()
        if (old.isNotBlank() && old != newPath) File(old).delete()
        update { it.copy(photoPath = newPath) }
    }

    fun deletePhoto() {
        val old = _state.value.note?.photoPath.orEmpty()
        if (old.isNotBlank()) File(old).delete()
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
