package com.driplab.app.ui.note

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.repository.BrewNoteRepositoryImpl
import com.driplab.app.data.repository.FrenchPressNoteRepositoryImpl
import com.driplab.app.data.repository.MokaPotNoteRepositoryImpl
import com.driplab.app.data.repository.PortableCoffeeNoteRepositoryImpl
import com.driplab.app.data.repository.VietnameseDripNoteRepositoryImpl
import com.driplab.app.domain.model.BrewMethod
import com.driplab.app.domain.model.BrewNote
import com.driplab.app.domain.model.FrenchPressNote
import com.driplab.app.domain.model.MokaPotNote
import com.driplab.app.domain.model.PortableCoffeeNote
import com.driplab.app.domain.model.VietnameseDripNote
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

data class NoteUiState(
    val entries: List<TimelineEntry> = emptyList(),
    val searchQuery: String = "",
    val expandedKeys: Set<String> = defaultExpandedKeys(System.currentTimeMillis()),
    val matchKeys: List<String> = emptyList(),
    val currentMatchIndex: Int = 0,
    val highlightKey: String? = null,
    val showEditDialog: Boolean = false,
    val editingNote: BrewNote? = null,
    val deleteTarget: TimelineEntry? = null,
    val toastMessage: String? = null
)

@HiltViewModel
class NoteViewModel @Inject constructor(
    private val brewNoteRepository: BrewNoteRepositoryImpl,
    private val frenchPressNoteRepository: FrenchPressNoteRepositoryImpl,
    private val vietnameseDripNoteRepository: VietnameseDripNoteRepositoryImpl,
    private val mokaPotNoteRepository: MokaPotNoteRepositoryImpl,
    private val portableCoffeeNoteRepository: PortableCoffeeNoteRepositoryImpl
) : ViewModel() {

    private val _uiState = MutableStateFlow(NoteUiState())
    val uiState: StateFlow<NoteUiState> = _uiState.asStateFlow()

    private var preSearchExpanded: Set<String>? = null
    private var expansionInitialized: Boolean = false

    private data class NoteBundle(
        val pourOver: List<BrewNote>,
        val frenchPress: List<FrenchPressNote>,
        val vietnameseDrip: List<VietnameseDripNote>,
        val mokaPot: List<MokaPotNote>,
        val portableCoffee: List<PortableCoffeeNote>
    )

    init {
        viewModelScope.launch {
            combine(
                brewNoteRepository.observeAllNotes(),
                frenchPressNoteRepository.observeNotes(),
                vietnameseDripNoteRepository.observeNotes(),
                mokaPotNoteRepository.observeNotes(),
                portableCoffeeNoteRepository.observeNotes()
            ) { pourOver, frenchPress, vietnameseDrip, mokaPot, portableCoffee ->
                NoteBundle(pourOver, frenchPress, vietnameseDrip, mokaPot, portableCoffee)
            }.collect { bundle ->
                val entries = buildEntries(bundle.pourOver, bundle.frenchPress, bundle.vietnameseDrip, bundle.mokaPot, bundle.portableCoffee)
                val state = _uiState.value
                val query = state.searchQuery
                val matches = if (query.isBlank()) {
                    emptyList()
                } else {
                    entries.filter { matchesQuery(it, query) }
                }
                val now = System.currentTimeMillis()
                val defaultKeys = if (!expansionInitialized && entries.isNotEmpty()) {
                    expansionInitialized = true
                    defaultExpandedKeys(now, entries)
                } else {
                    null
                }
                val expanded = when {
                    query.isNotBlank() -> allKeysForEntries(matches, now)
                    defaultKeys != null -> defaultKeys
                    else -> state.expandedKeys
                }
                val newIndex = if (matches.isEmpty()) 0 else state.currentMatchIndex.coerceIn(0, matches.size - 1)
                val highlight = state.highlightKey?.takeIf { key -> entries.any { it.key == key } }
                _uiState.value = state.copy(
                    entries = entries,
                    matchKeys = matches.map { it.key },
                    currentMatchIndex = newIndex,
                    highlightKey = highlight,
                    expandedKeys = expanded
                )
            }
        }
    }

    private fun buildEntries(
        pourOver: List<BrewNote>,
        frenchPress: List<FrenchPressNote>,
        vietnameseDrip: List<VietnameseDripNote>,
        mokaPot: List<MokaPotNote>,
        portableCoffee: List<PortableCoffeeNote>
    ): List<TimelineEntry> {
        val hp = pourOver.map { note ->
            TimelineEntry(
                key = "POUR_OVER_${note.id}",
                id = note.id,
                method = BrewMethod.POUR_OVER,
                recipeName = note.recipeName,
                brewDate = note.brewDate,
                totalSeconds = note.totalTime,
                rating = note.rating,
                review = note.review,
                notes = note.notes,
                photoPath = note.photoPath,
                photoPaths = note.photoPaths,
                beanBrand = note.beanBrand,
                beanSpecies = note.beanSpecies,
                beanRoastLevel = note.beanRoastLevel,
                beanProcessMethod = note.beanProcessMethod,
                acidity = note.acidity,
                sweetness = note.sweetness,
                bitterness = note.bitterness,
                body = note.body,
                pourOver = note
            )
        }
        val fp = frenchPress.map { note ->
            TimelineEntry(
                key = "FRENCH_PRESS_${note.id}",
                id = note.id,
                method = BrewMethod.FRENCH_PRESS,
                recipeName = note.recipeName,
                brewDate = note.brewDate,
                totalSeconds = note.totalSeconds,
                rating = note.rating,
                review = note.review,
                notes = note.notes,
                photoPath = note.photoPath,
                photoPaths = note.photoPaths,
                beanBrand = note.beanBrand,
                beanSpecies = note.beanSpecies,
                beanRoastLevel = note.beanRoastLevel,
                beanProcessMethod = note.beanProcessMethod,
                acidity = note.acidity,
                sweetness = note.sweetness,
                bitterness = note.bitterness,
                body = note.body,
                frenchPress = note
            )
        }
        val vn = vietnameseDrip.map { note ->
            TimelineEntry(
                key = "VIETNAM_DRIP_${note.id}",
                id = note.id,
                method = BrewMethod.VIETNAM_DRIP,
                recipeName = note.recipeName,
                brewDate = note.brewDate,
                totalSeconds = note.totalSeconds,
                rating = note.rating,
                review = note.review,
                notes = note.notes,
                photoPath = note.photoPath,
                photoPaths = note.photoPaths,
                beanBrand = note.beanBrand,
                beanSpecies = note.beanSpecies,
                beanRoastLevel = note.beanRoastLevel,
                beanProcessMethod = note.beanProcessMethod,
                acidity = note.acidity,
                sweetness = note.sweetness,
                bitterness = note.bitterness,
                body = note.body,
                vietnameseDrip = note
            )
        }
        val mk = mokaPot.map { note ->
            TimelineEntry(
                key = "MOKA_POT_${note.id}",
                id = note.id,
                method = BrewMethod.MOKA_POT,
                recipeName = note.recipeName,
                brewDate = note.brewDate,
                totalSeconds = note.totalSeconds,
                rating = note.rating,
                review = note.review,
                notes = note.notes,
                photoPath = note.photoPath,
                photoPaths = note.photoPaths,
                beanBrand = note.beanBrand,
                beanSpecies = note.beanSpecies,
                beanRoastLevel = note.beanRoastLevel,
                beanProcessMethod = note.beanProcessMethod,
                acidity = note.acidity,
                sweetness = note.sweetness,
                bitterness = note.bitterness,
                body = note.body,
                mokaPot = note
            )
        }
        val pc = portableCoffee.map { note ->
            TimelineEntry(
                key = "PORTABLE_COFFEE_${note.id}",
                id = note.id,
                method = BrewMethod.PORTABLE_COFFEE,
                recipeName = note.recipeName,
                brewDate = note.brewDate,
                totalSeconds = note.totalSeconds,
                rating = note.rating,
                review = note.review,
                notes = note.notes,
                photoPath = note.photoPath,
                photoPaths = note.photoPaths,
                beanBrand = note.beanBrand,
                beanSpecies = note.beanSpecies,
                beanRoastLevel = note.beanRoastLevel,
                beanProcessMethod = note.beanProcessMethod,
                acidity = note.acidity,
                sweetness = note.sweetness,
                bitterness = note.bitterness,
                body = note.body,
                portableCoffee = note
            )
        }
        return (hp + fp + vn + mk + pc).sortedByDescending { it.brewDate }
    }

    private fun matchesQuery(entry: TimelineEntry, query: String): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return true
        return entry.recipeName.contains(q, ignoreCase = true) ||
            entry.review.contains(q, ignoreCase = true) ||
            entry.notes.contains(q, ignoreCase = true)
    }

    fun updateSearchQuery(query: String) {
        val state = _uiState.value
        if (state.searchQuery.isBlank() && query.isNotBlank()) {
            preSearchExpanded = state.expandedKeys
        }
        if (query.isBlank()) {
            val restored = preSearchExpanded ?: defaultExpandedKeys(System.currentTimeMillis(), state.entries)
            preSearchExpanded = null
            _uiState.value = state.copy(
                searchQuery = "",
                matchKeys = emptyList(),
                currentMatchIndex = 0,
                highlightKey = null,
                expandedKeys = restored
            )
        } else {
            val matches = state.entries.filter { matchesQuery(it, query) }
            _uiState.value = state.copy(
                searchQuery = query,
                matchKeys = matches.map { it.key },
                currentMatchIndex = 0,
                highlightKey = null,
                expandedKeys = allKeysForEntries(matches, System.currentTimeMillis())
            )
        }
    }

    fun nextMatch() {
        val state = _uiState.value
        if (state.matchKeys.isEmpty()) return
        val idx = (state.currentMatchIndex + 1) % state.matchKeys.size
        _uiState.value = state.copy(
            currentMatchIndex = idx,
            highlightKey = state.matchKeys[idx]
        )
    }

    fun previousMatch() {
        val state = _uiState.value
        if (state.matchKeys.isEmpty()) return
        val idx = if (state.currentMatchIndex - 1 < 0) state.matchKeys.size - 1 else state.currentMatchIndex - 1
        _uiState.value = state.copy(
            currentMatchIndex = idx,
            highlightKey = state.matchKeys[idx]
        )
    }

    fun toggleGroup(key: String) {
        expansionInitialized = true
        val expanded = _uiState.value.expandedKeys.toMutableSet()
        if (!expanded.add(key)) expanded.remove(key)
        _uiState.value = _uiState.value.copy(expandedKeys = expanded)
    }

    fun expandAll() {
        expansionInitialized = true
        val state = _uiState.value
        val entries = if (state.searchQuery.isBlank()) {
            state.entries
        } else {
            state.entries.filter { matchesQuery(it, state.searchQuery) }
        }
        _uiState.value = state.copy(expandedKeys = allKeysForEntries(entries, System.currentTimeMillis()))
    }

    fun collapseAll() {
        expansionInitialized = true
        _uiState.value = _uiState.value.copy(expandedKeys = emptySet())
    }

    fun requestDelete(entry: TimelineEntry) {
        _uiState.value = _uiState.value.copy(deleteTarget = entry)
    }

    fun dismissDelete() {
        _uiState.value = _uiState.value.copy(deleteTarget = null)
    }

    fun confirmDelete(deletePhoto: Boolean) {
        val target = _uiState.value.deleteTarget ?: return
        if (deletePhoto) {
            com.driplab.app.core.photo.NotePhotoUtils.deletePhotoFiles(target.photoPath, target.photoPaths)
        }
        viewModelScope.launch {
            when (target.method) {
                BrewMethod.FRENCH_PRESS -> frenchPressNoteRepository.deleteNote(target.id)
                BrewMethod.VIETNAM_DRIP -> vietnameseDripNoteRepository.deleteNote(target.id)
                BrewMethod.MOKA_POT -> mokaPotNoteRepository.deleteNote(target.id)
                BrewMethod.PORTABLE_COFFEE -> portableCoffeeNoteRepository.deleteNote(target.id)
                else -> brewNoteRepository.deleteNote(target.id)
            }
            _uiState.value = _uiState.value.copy(deleteTarget = null, toastMessage = "笔记已删除")
        }
    }

    fun clearToastMessage() {
        _uiState.value = _uiState.value.copy(toastMessage = null)
    }

    fun showEditDialog(note: BrewNote) {
        _uiState.value = _uiState.value.copy(showEditDialog = true, editingNote = note)
    }

    fun dismissEditDialog() {
        _uiState.value = _uiState.value.copy(showEditDialog = false, editingNote = null)
    }

    fun saveEditedNote(note: BrewNote) {
        viewModelScope.launch {
            brewNoteRepository.updateNote(note)
            _uiState.value = _uiState.value.copy(showEditDialog = false, editingNote = null)
        }
    }
}
