package fr.unica.miage.komeet.chat

import fr.unica.miage.komeet.*
import fr.unica.miage.komeet.api.dto.AuthResponse
import fr.unica.miage.komeet.api.dto.RegisterRequest
import fr.unica.miage.komeet.application.chat.*
import fr.unica.miage.komeet.infrastructure.repository.ChatStore
import io.ktor.client.call.body
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.*

class ChatRoutesTest {
    @Test fun `routes require authentication and isolate histories`() = testApplication {
        val context = TestContext.create()
        context.profileRepository.saveAll(listOf(sampleProfile("p1")))
        val service = ChatService(ChatStore(context.database), context.profileRepository,
            ChatResponder { _, _, message -> "Réponse à $message" })
        val client = setupTestApp(context, service)
        assertEquals(HttpStatusCode.Unauthorized, client.get("/api/v1/conversations/p1/messages").status)
        val alice = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("alice@example.com", "Password123", "Alice"))
        }.body<AuthResponse>().accessToken
        val bob = client.post("/api/v1/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(RegisterRequest("bob@example.com", "Password123", "Bob"))
        }.body<AuthResponse>().accessToken
        val request = SendChatRequest("Bonjour", "request1")
        val answer = client.post("/api/v1/conversations/p1/messages") {
            bearerAuth(alice); contentType(ContentType.Application.Json); setBody(request)
        }
        assertEquals(HttpStatusCode.OK, answer.status)
        assertEquals(2, answer.body<ChatReply>().messages.size)
        val duplicate = client.post("/api/v1/conversations/p1/messages") {
            bearerAuth(alice); contentType(ContentType.Application.Json); setBody(request)
        }.body<ChatReply>()
        assertEquals(answer.body<ChatReply>(), duplicate)
        val own = client.get("/api/v1/conversations/p1/messages") { bearerAuth(alice) }.body<ChatHistory>()
        val other = client.get("/api/v1/conversations/p1/messages") { bearerAuth(bob) }.body<ChatHistory>()
        assertEquals(2, own.messages.size)
        assertTrue(other.messages.isEmpty())
    }
}
