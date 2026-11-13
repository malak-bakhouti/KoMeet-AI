package fr.unica.miage.komeet.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.repository.ChatRepository
import fr.unica.miage.komeet.data.remote.dto.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

data class ChatUiState(
    val history: ChatHistory? = null, val draft: String = "", val loading: Boolean = false,
    val sending: Boolean = false, val olderLoading: Boolean = false, val error: String? = null
)
class ChatViewModel(private val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state = _state.asStateFlow()
    private var profileId: String? = null
    private var pending: SendChatRequest? = null
    fun load(id: String) {
        if (_state.value.loading || (profileId == id && _state.value.history != null)) return
        profileId = id
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            repository.history(id).fold(
                onSuccess = { h -> _state.update { it.copy(history = h, loading = false) } },
                onFailure = { e -> _state.update { it.copy(loading = false, error = e.message ?: "Chargement impossible.") } }
            )
        }
    }
    fun draft(value: String) { if (!_state.value.sending) _state.update { it.copy(draft = value.take(2000)) } }
    fun send() {
        val id = profileId ?: return
        val text = _state.value.draft.trim()
        if (text.isEmpty() || _state.value.sending || _state.value.history == null) return
        val request = pending?.takeIf { it.message == text }
            ?: SendChatRequest(text, UUID.randomUUID().toString())
        pending = request
        _state.update { it.copy(sending = true, error = null) }
        viewModelScope.launch {
            repository.send(id, request).fold(
                onSuccess = { reply ->
                    pending = null
                    _state.update { state -> state.copy(sending = false, draft = "", history = state.history?.let {
                        it.copy(messages = (it.messages + reply.messages).distinctBy { m -> m.id })
                    }) }
                },
                onFailure = { e -> _state.update { it.copy(sending = false, error = e.message ?: "Envoi impossible. Réessaie.") } }
            )
        }
    }
    fun older() {
        val id = profileId ?: return
        val h = _state.value.history ?: return
        if (!h.hasMore || _state.value.olderLoading) return
        _state.update { it.copy(olderLoading = true, error = null) }
        viewModelScope.launch {
            repository.history(id, h.oldestTurnId).fold(
                onSuccess = { older -> _state.update { s -> s.copy(olderLoading = false, history = s.history?.let {
                    it.copy(messages = (older.messages + it.messages).distinctBy { m -> m.id },
                        hasMore = older.hasMore, oldestTurnId = older.oldestTurnId)
                }) } },
                onFailure = { e -> _state.update { it.copy(olderLoading = false, error = e.message) } }
            )
        }
    }
}
data class ConversationsUiState(val items: List<ConversationDto> = emptyList(), val loading: Boolean = false, val error: String? = null)
class ConversationsViewModel(private val repository: ChatRepository) : ViewModel() {
    private val _state = MutableStateFlow(ConversationsUiState())
    val state = _state.asStateFlow()
    fun load() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch { repository.conversations().fold(
            onSuccess = { r -> _state.value = ConversationsUiState(items = r.items) },
            onFailure = { e -> _state.update { it.copy(loading = false, error = e.message ?: "Chargement impossible.") } }
        ) }
    }
}
