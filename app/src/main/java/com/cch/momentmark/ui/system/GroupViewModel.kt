package com.cch.momentmark.ui.system

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cch.momentmark.data.AppContainer
import com.cch.momentmark.data.repository.Group
import com.cch.momentmark.data.repository.GroupRepositoryPort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.CancellationException

data class GroupUiState(
    val groups: List<Group> = emptyList(),
    val errorMessage: String? = null,
    val editorOpen: Boolean = false,
    val draftName: String = "",
    val draftIconKey: String = "✨",
    val isSaving: Boolean = false,
    val editorError: String? = null,
)

class GroupViewModel(private val repository: GroupRepositoryPort, private val onCleared: (() -> Unit)? = null) : ViewModel() {
    private val _uiState = MutableStateFlow(GroupUiState())
    val uiState = _uiState.asStateFlow()
    init { viewModelScope.launch { repository.observeAll().collect { groups -> _uiState.update { it.copy(groups = groups) } } } }
    fun openCreate() {
        if (_uiState.value.isSaving) return
        _uiState.update { it.copy(editorOpen = true, draftName = "", draftIconKey = "✨", editorError = null) }
    }
    fun updateName(name: String) {
        if (!_uiState.value.isSaving) _uiState.update { it.copy(draftName = name, editorError = null) }
    }
    fun updateIcon(iconKey: String) {
        if (!_uiState.value.isSaving) _uiState.update { it.copy(draftIconKey = iconKey, editorError = null) }
    }
    fun dismissEditor() {
        if (!_uiState.value.isSaving) _uiState.update { it.copy(editorOpen = false, editorError = null) }
    }
    fun confirmCreate() {
        val draft = _uiState.value
        if (!draft.editorOpen || draft.isSaving) return
        val error = when {
            draft.draftName.isBlank() -> "请填写组别名称。"
            draft.draftIconKey.isBlank() -> "请选择 Emoji 表情。"
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(editorError = error) }
            return
        }
        _uiState.update { it.copy(isSaving = true, editorError = null) }
        viewModelScope.launch {
            try {
                repository.create(draft.draftName.trim(), draft.draftIconKey.trim())
                    .onSuccess { _uiState.update { it.copy(isSaving = false, editorOpen = false, editorError = null) } }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        _uiState.update { it.copy(isSaving = false, editorError = error.message ?: "分组创建失败，请重试。") }
                    }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                _uiState.update { it.copy(isSaving = false, editorError = error.message ?: "分组创建失败，请重试。") }
            }
        }
    }
    fun create(name: String) = viewModelScope.launch { repository.create(name).onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } } }
    fun rename(id: String, name: String) = viewModelScope.launch { repository.rename(id, name).onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } } }
    fun dissolve(id: String) = viewModelScope.launch { repository.dissolve(id).onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } } }
    fun reorder(ids: List<String>) = viewModelScope.launch { repository.reorder(ids).onFailure { e -> _uiState.update { it.copy(errorMessage = e.message) } } }
    override fun onCleared() { onCleared?.invoke(); super.onCleared() }
}

class GroupViewModelFactory(context: Context) : ViewModelProvider.Factory {
    private val appContext = context.applicationContext
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(GroupViewModel::class.java))
        val container = AppContainer.get(appContext)
        @Suppress("UNCHECKED_CAST")
        return GroupViewModel(container.groupRepository) as T
    }
}
