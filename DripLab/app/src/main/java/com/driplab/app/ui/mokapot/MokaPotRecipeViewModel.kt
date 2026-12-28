package com.driplab.app.ui.mokapot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.driplab.app.data.MokaPotSession
import com.driplab.app.domain.model.MokaPotRecipe
import com.driplab.app.domain.repository.MokaPotRecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MokaPotRecipeListState(
    val recipes: List<MokaPotRecipe> = emptyList(),
    val isLoading: Boolean = true,
    val exportText: String? = null,
    val navigationTarget: MokaPotRecipeNavigation? = null,
    val selectedRecipeName: String? = null,
    val importErrors: List<String>? = null
)

sealed class MokaPotRecipeNavigation {
    data class EditRecipe(val recipeId: Long) : MokaPotRecipeNavigation()
    data class EditImported(val recipeJson: String) : MokaPotRecipeNavigation()
}

@HiltViewModel
class MokaPotRecipeViewModel @Inject constructor(
    private val repository: MokaPotRecipeRepository,
    private val session: MokaPotSession
) : ViewModel() {

    private val _state = MutableStateFlow(MokaPotRecipeListState())
    val state: StateFlow<MokaPotRecipeListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeRecipes().collect { list ->
                _state.value = _state.value.copy(recipes = list, isLoading = false)
            }
        }
    }

    fun selectRecipe(recipe: MokaPotRecipe) {
        session.selectRecipe(recipe.id)
        _state.value = _state.value.copy(selectedRecipeName = recipe.name)
    }

    fun clearSelectedRecipe() {
        _state.value = _state.value.copy(selectedRecipeName = null)
    }

    fun deleteRecipe(recipe: MokaPotRecipe) {
        if (recipe.isDefault) return
        viewModelScope.launch { repository.deleteRecipe(recipe.id) }
    }

    fun exportRecipe(recipe: MokaPotRecipe) {
        viewModelScope.launch {
            val text = repository.exportRecipe(recipe.id)
            _state.value = _state.value.copy(exportText = text)
        }
    }

    fun clearExportText() {
        _state.value = _state.value.copy(exportText = null)
    }

    fun editRecipe(recipe: MokaPotRecipe) {
        _state.value = _state.value.copy(
            navigationTarget = MokaPotRecipeNavigation.EditRecipe(recipe.id)
        )
    }

    fun importRecipeText(text: String) {
        viewModelScope.launch {
            val result = repository.importRecipe(text)
            if (result.success && result.recipe != null) {
                val json = com.google.gson.Gson().toJson(result.recipe)
                _state.value = _state.value.copy(
                    navigationTarget = MokaPotRecipeNavigation.EditImported(json),
                    importErrors = null
                )
            } else {
                _state.value = _state.value.copy(importErrors = result.errors)
            }
        }
    }

    fun clearNavigation() {
        _state.value = _state.value.copy(navigationTarget = null)
    }

    fun clearImportErrors() {
        _state.value = _state.value.copy(importErrors = null)
    }
}
