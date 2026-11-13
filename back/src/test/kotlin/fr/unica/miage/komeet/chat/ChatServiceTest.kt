package fr.unica.miage.komeet.chat

import fr.unica.miage.komeet.application.chat.*
import fr.unica.miage.komeet.domain.model.*
import fr.unica.miage.komeet.domain.repository.*
import fr.unica.miage.komeet.domain.error.*
import fr.unica.miage.komeet.infrastructure.database.DatabaseFactory
import fr.unica.miage.komeet.infrastructure.repository.ChatStore
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Instant

class ChatServiceTest {
    private val profile = Profile("p1", "Camille", "Martin", null, 28,
        location = Location(city = "Nice"), thumbnailUrl = "", pictureUrl = "",
        source = "test", sourceId = null, createdAt = Instant.now())
    private val profiles = object : ProfileRepository {
        override fun findById(id: String) = profile.takeIf { id == it.id }
        override fun findAll(params: ProfileSearchParams) = PaginatedResult(listOf(profile), 1L, 1, 100)
        override fun saveAll(profiles: List<Profile>) = profiles.size
        override fun count() = 1L
        override fun deleteAll() = Unit
    }
    private val store = ChatStore(DatabaseFactory.connect(":memory:"))
    private var calls = 0
    private var past: List<ChatMessage> = emptyList()
    private val service = ChatService(store, profiles, ChatResponder { system, history, text ->
        calls++
        assertTrue(system.contains("Camille"))
        past = history
        "Bonjour, tu as dit : $text"
    })
    @Test fun `visible introduction uses persisted tastes and is passed to model`() = runBlocking {
        val character = service.persona("p1")
        val history = service.history("alice", "p1", null)
        val tastes = character.systemPrompt.substringAfter("Tu aimes ").substringBefore(". Ces goûts")
        assertTrue(history.persona.introduction.contains(tastes))
        var actualPrompt = ""
        val checking = ChatService(store, profiles, ChatResponder { system, _, _ ->
            actualPrompt = system
            "Bonjour !"
        })
        checking.send("alice", "p1", SendChatRequest("Salut", "intro-check"))
        assertTrue(actualPrompt.contains(history.persona.introduction))
        assertEquals(character, store.persona("p1"))
    }
    @Test fun `personality is persisted and stable`() {
        val p = service.persona("p1")
        assertEquals(p, store.persona("p1"))
        assertEquals(p, service.persona("p1"))
    }
    @Test fun `history is separated by user and profile`() = runBlocking {
        service.send("alice", "p1", SendChatRequest("Salut", "req1"))
        assertEquals(2, service.history("alice", "p1", null).messages.size)
        assertTrue(service.history("bob", "p1", null).messages.isEmpty())
        assertTrue(service.conversations("bob").items.isEmpty())
        assertEquals("p1", service.conversations("alice").items.single().profileId)
    }
    @Test fun `retry is idempotent and reuses stored answer`() = runBlocking {
        val req = SendChatRequest("Salut", "same-id")
        val first = service.send("alice", "p1", req)
        assertEquals(first, service.send("alice", "p1", req))
        assertEquals(1, calls)
        assertEquals(2, service.history("alice", "p1", null).messages.size)
    }
    @Test fun `same request id cannot be used for a different message`() {
        runBlocking { service.send("alice", "p1", SendChatRequest("Salut", "req1")) }
        assertThrows<ValidationException> {
            runBlocking { service.send("alice", "p1", SendChatRequest("Autre", "req1")) }
        }
    }
    @Test fun `model receives previous user and assistant messages`() = runBlocking {
        service.send("alice", "p1", SendChatRequest("Je m'appelle Malak", "r1"))
        service.send("alice", "p1", SendChatRequest("Quel est mon prénom ?", "r2"))
        assertEquals(listOf("user", "assistant"), past.map { it.role })
        assertEquals("Je m'appelle Malak", past.first().content)
    }
    @Test fun `provider failure does not save an incomplete exchange`() {
        val broken = ChatService(store, profiles, ChatResponder { _, _, _ -> error("offline") })
        assertThrows<DomainException> {
            runBlocking { broken.send("alice", "p1", SendChatRequest("Salut", "r1")) }
        }
        assertTrue(store.turns("alice", "p1").isEmpty())
    }
    @Test fun `invalid input is rejected before calling model`() {
        assertThrows<ValidationException> {
            runBlocking { service.send("alice", "p1", SendChatRequest(" ", "r1")) }
        }
        assertThrows<ValidationException> {
            runBlocking { service.send("alice", "p1", SendChatRequest("a".repeat(2001), "r1")) }
        }
        assertEquals(0, calls)
    }
    @Test fun `unknown contact is rejected`() {
        assertThrows<ProfileNotFoundException> {
            runBlocking { service.send("alice", "missing", SendChatRequest("Salut", "r1")) }
        }
    }
    @Test fun `messages remain readable through a new service instance`() = runBlocking {
        service.send("alice", "p1", SendChatRequest("Salut", "r1"))
        val reopened = ChatService(store, profiles, ChatResponder { _, _, _ -> "OK" })
        assertEquals(2, reopened.history("alice", "p1", null).messages.size)
    }
    @Test fun `history cursor returns earlier complete turns`() = runBlocking {
        repeat(103) { store.append("alice", "p1", "r$it", "Question $it", "Réponse $it") }
        val recent = service.history("alice", "p1", null)
        assertTrue(recent.hasMore)
        assertEquals(200, recent.messages.size)
        val earlier = service.history("alice", "p1", recent.oldestTurnId)
        assertFalse(earlier.hasMore)
        assertEquals(6, earlier.messages.size)
        assertEquals("Question 0", earlier.messages.first().content)
    }
}
