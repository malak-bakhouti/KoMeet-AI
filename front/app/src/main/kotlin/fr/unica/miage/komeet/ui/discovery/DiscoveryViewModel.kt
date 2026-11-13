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
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import fr.unica.miage.komeet.data.local.SessionDataStore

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
    private val authRepository: AuthRepository,
    private val session: SessionDataStore
) : ViewModel() {

    private val _uiState = MutableStateFlow(DiscoveryUiState())
    val uiState: StateFlow<DiscoveryUiState> = _uiState.asStateFlow()

    private var isLiking = false

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            session.searchFiltersFlow.distinctUntilChanged().collect {
                loadProfiles()
            }
        }
    }

    fun loadProfiles() {
        loadJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                lastActionMessage = null
            )
        }

        loadJob = viewModelScope.launch {
            val local = session.searchFiltersFlow.first()
            val preferencesResult = profileRepository.getPreferences()
            currentCoroutineContext().ensureActive()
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

            // La ville est filtrée localement : l'API n'a pas de paramètre city.
            // Toutes les pages sont parcourues avant ce filtrage.
            val profiles = mutableListOf<ProfileDto>()
            var page = 1
            var totalPages: Int
            do {
                val result = profileRepository.getProfiles(
                    page = page, pageSize = 30,
                    minAge = preferences.minAge, maxAge = preferences.maxAge,
                    country = preferences.country?.trim()?.takeIf { it.isNotBlank() },
                    gender = local.gender.takeIf { it.isNotBlank() },
                    department = local.department.takeIf { it.isNotBlank() }
                )
                currentCoroutineContext().ensureActive()
                val response = result.getOrNull()
                if (response == null) {
                    _uiState.update { it.copy(isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Impossible de charger les profils.") }
                    return@launch
                }
                profiles += response.items.filter {
                    local.city.isBlank() || it.location.city.equals(local.city.trim(), ignoreCase = true)
                }
                totalPages = response.pagination.totalPages
                page++
            } while (page <= totalPages)
            _uiState.update { it.copy(profiles = profiles.distinctBy { profile -> profile.id },
                currentIndex = 0, isLoading = false, errorMessage = null) }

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

    private var isLoggingOut = false

    fun logout(onLoggedOut: () -> Unit) {
        if (isLoggingOut) return
        isLoggingOut = true
        loadJob?.cancel()
        viewModelScope.launch {
            try {
                authRepository.logout().fold(
                    onSuccess = { onLoggedOut() },
                    onFailure = { error ->
                        _uiState.update { it.copy(errorMessage = error.message ?: "Échec de déconnexion.") }
                    }
                )
            } finally {
                isLoggingOut = false
            }
        }
    }
}