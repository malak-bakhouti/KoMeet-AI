package fr.unica.miage.komeet.application.chat

import kotlinx.serialization.Serializable

@Serializable
data class ChatMessage(val id: String, val role: String, val content: String, val createdAt: String)
@Serializable
data class PersonaDto(val name: String, val mood: String, val style: String,
    val introduction: String = "", val pictureUrl: String = "")
@Serializable
data class ChatHistory(val profileId: String, val persona: PersonaDto,
    val messages: List<ChatMessage>, val hasMore: Boolean = false, val oldestTurnId: Int? = null)
@Serializable
data class SendChatRequest(val message: String, val requestId: String)
@Serializable
data class ChatReply(val requestId: String, val messages: List<ChatMessage>)
@Serializable
data class ConversationDto(val profileId: String, val name: String, val pictureUrl: String,
    val lastMessage: String, val updatedAt: String)
@Serializable
data class ConversationsDto(val items: List<ConversationDto>)
data class Persona(val profileId: String, val systemPrompt: String, val mood: String, val style: String)
data class ChatTurn(val id: Int, val requestId: String, val userText: String,
    val assistantText: String, val createdAt: String) {
    fun messages() = listOf(ChatMessage("$id-user", "user", userText, createdAt),
        ChatMessage("$id-assistant", "assistant", assistantText, createdAt))
}
fun interface ChatResponder {
    suspend fun respond(systemPrompt: String, history: List<ChatMessage>, message: String): String
}
