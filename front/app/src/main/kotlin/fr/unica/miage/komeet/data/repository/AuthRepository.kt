package fr.unica.miage.komeet.data.repository

import fr.unica.miage.komeet.data.local.SessionDataStore
import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource
import fr.unica.miage.komeet.data.remote.dto.LoginRequest
import fr.unica.miage.komeet.data.remote.dto.RegisterRequest
import fr.unica.miage.komeet.data.remote.dto.UserDto
import io.ktor.client.HttpClient
import io.ktor.client.plugins.auth.authProvider
import io.ktor.client.plugins.auth.providers.BearerAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface AuthRepository {
    val isLoggedIn: Flow<Boolean>
    val currentUser: Flow<UserDto?>

    suspend fun login(email: String, password: String): Result<UserDto>
    suspend fun register(email: String, password: String, displayName: String): Result<UserDto>
    suspend fun logout(): Result<Unit>
}

class AuthRepositoryImpl(
    private val remoteSource: KoMeetRemoteSource,
    private val sessionDataStore: SessionDataStore,
    private val client: HttpClient
) : AuthRepository {

    override val isLoggedIn: Flow<Boolean> = sessionDataStore.accessTokenFlow.map { !it.isNullOrBlank() }
    override val currentUser: Flow<UserDto?> = sessionDataStore.currentUserFlow

    override suspend fun login(email: String, password: String): Result<UserDto> {
        return try {
            val response = remoteSource.login(LoginRequest(email = email.trim(), password = password))
            sessionDataStore.saveSession(response.accessToken, response.user)
            clearCachedTokens()
            Result.success(response.user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(email: String, password: String, displayName: String): Result<UserDto> {
        return try {
            val response = remoteSource.register(
                RegisterRequest(
                    email = email.trim(),
                    password = password,
                    displayName = displayName.trim()
                )
            )
            sessionDataStore.saveSession(response.accessToken, response.user)
            clearCachedTokens()
            Result.success(response.user)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            try {
                withTimeoutOrNull(1500) { remoteSource.logout() }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Logout endpoint call is best-effort for stateless JWT
            }
            sessionDataStore.clearSession()
            clearCachedTokens()
            Result.success(Unit)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun clearCachedTokens() {
        client.authProvider<BearerAuthProvider>()?.clearToken()
    }

}
