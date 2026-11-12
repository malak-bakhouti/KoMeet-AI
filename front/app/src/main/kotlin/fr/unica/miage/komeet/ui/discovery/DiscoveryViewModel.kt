package fr.unica.miage.komeet.ui.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.unica.miage.komeet.data.remote.dto.ProfileDto
import fr.unica.miage.komeet.data.repository.AuthRepository
import fr.unica.miage.komeet.data.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DiscoveryUiState(
    val profiles: List<ProfileDto> = emptyList(),
    val currentIndex: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val lastActionMessage: String? = null
) {
    val currentProfile: ProfileDto?
        get() = profiles.getOrNull(currentIndex)
}

class DiscoveryViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()

    private var isLiking = false

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        if (_uiState.value.isLoading || isLiking) return

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                lastActionMessage = null
            )
        }

        viewModelScope.launch {
            val preferencesResult = profileRepository.getPreferences()
            val preferences = preferencesResult.getOrNull()

            if (preferences == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = preferencesResult
                            .exceptionOrNull()
                            ?.message
                            ?: "Impossible de charger les préférences."
                    )
                }

                return@launch
            }

            val result = profileRepository.getProfiles(
                page = 1,
                pageSize = 30,
                minAge = preferences.minAge,
                maxAge = preferences.maxAge,
                country = preferences.country
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            )

            result.fold(
                onSuccess = { response ->
                    _uiState.update {
                        it.copy(
                            profiles = response.items,
                            currentIndex = 0,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message
                                ?: "Impossible de charger les profils."
                        )
                    }
                }
            )
        }
    }

    fun likeCurrentProfile() {
        if (isLiking || _uiState.value.isLoading) return

        val profile = _uiState.value.currentProfile ?: return

        isLiking = true

        _uiState.update {
            it.copy(
                errorMessage = null,
                lastActionMessage = null
            )
        }

        viewModelScope.launch {
            try {
                profileRepository.likeProfile(profile.id).fold(
                    onSuccess = {
                        advanceToNextProfile(
                            actionMessage =
                                "❤️ ${profile.firstName} ajouté aux favoris !"
                        )
                    },
                    onFailure = { error ->
                        _uiState.update {
                            it.copy(
                                errorMessage = error.message
                                    ?: "Impossible d’ajouter ce profil aux favoris."
                            )
                        }
                    }
                )
            } finally {
                isLiking = false
            }
        }
    }

    fun passCurrentProfile() {
        if (isLiking || _uiState.value.isLoading) return
        if (_uiState.value.currentProfile == null) return

        advanceToNextProfile(
            actionMessage = "❌ Profil passé"
        )
    }

    private fun advanceToNextProfile(actionMessage: String) {
        _uiState.update {
            it.copy(
                currentIndex = it.currentIndex + 1,
                errorMessage = null,
                lastActionMessage = actionMessage
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onLoggedOut()
        }
    }
}