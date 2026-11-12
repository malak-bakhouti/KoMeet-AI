package fr.unica.miage.komeet.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val profiles: List<ProfileDto> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val removingIds: Set<String> = emptySet()
)

class FavoritesViewModel(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState = _uiState.asStateFlow()

    init {
        loadFavorites()
    }

    fun loadFavorites() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, errorMessage = null)
            }

            val profiles = mutableListOf<ProfileDto>()
            var page = 1
            var totalPages = 1

            do {
                val result = profileRepository.getFavorites(
                    page = page,
                    pageSize = 20
                )

                val response = result.getOrNull()

                if (response == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.exceptionOrNull()?.message
                                ?: "Impossible de charger les favoris."
                        )
                    }
                    return@launch
                }

                profiles.addAll(response.items.map { it.profile })
                totalPages = response.pagination.totalPages
                page++
            } while (page <= totalPages)

            _uiState.update {
                it.copy(
                    profiles = profiles.distinctBy { profile -> profile.id },
                    isLoading = false
                )
            }
        }
    }

    fun removeFavorite(profileId: String) {
        if (_uiState.value.isLoading ||
            profileId in _uiState.value.removingIds
        ) return

        _uiState.update {
            it.copy(
                removingIds = it.removingIds + profileId,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            profileRepository.removeFavorite(profileId).fold(
                onSuccess = {
                    _uiState.update { state ->
                        state.copy(
                            profiles = state.profiles.filterNot {
                                it.id == profileId
                            },
                            removingIds = state.removingIds - profileId
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            removingIds = state.removingIds - profileId,
                            errorMessage = error.message
                                ?: "Impossible de supprimer ce favori."
                        )
                    }
                }
            )
        }
    }
}