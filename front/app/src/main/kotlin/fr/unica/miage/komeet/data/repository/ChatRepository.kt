package fr.unica.miage.komeet.data.repository

import fr.unica.miage.komeet.data.remote.KoMeetRemoteSource
import fr.unica.miage.komeet.data.remote.dto.*
import kotlinx.coroutines.CancellationException

class ChatRepository(private val source: KoMeetRemoteSource) {
    private suspend fun <T> safely(block: suspend () -> T): Result<T> {
        return try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    suspend fun conversations() = safely { source.conversations() }
    suspend fun history(id: String, before: Int? = null) = safely { source.chatHistory(id, before) }
    suspend fun send(id: String, request: SendChatRequest) = safely { source.sendChat(id, request) }
}
