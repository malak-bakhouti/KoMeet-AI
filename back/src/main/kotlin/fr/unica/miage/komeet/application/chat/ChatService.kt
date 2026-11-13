package fr.unica.miage.komeet.application.chat

import fr.unica.miage.komeet.domain.error.*
import fr.unica.miage.komeet.domain.repository.ProfileRepository
import fr.unica.miage.komeet.domain.repository.ProfileSearchParams
import fr.unica.miage.komeet.infrastructure.repository.ChatStore
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class ChatService(private val store: ChatStore, private val profiles: ProfileRepository,
    private val responder: ChatResponder) {
    // Verrous bornés : ordre des tours garanti, sans table de verrous qui grandit indéfiniment.
    private val locks = List(64) { Mutex() }
    private val generation = Semaphore(1) // Modèle local sur Mac 8 Go.

    fun persona(profileId: String): Persona {
        store.persona(profileId)?.let { return it }
        val p = profiles.findById(profileId) ?: throw ProfileNotFoundException(profileId)
        val index = Math.floorMod(profileId.hashCode(), 4)
        val moods = listOf("joyeux", "calme", "curieux", "enthousiaste")
        val styles = listOf("chaleureux, avec un humour léger", "posé et bienveillant",
            "curieux, avec des questions ouvertes", "dynamique et spontané")
        val hobbies = listOf("la randonnée et la cuisine", "la lecture et le cinéma",
            "la musique et les voyages", "le sport et la photographie")
        val prompt = """
            Tu incarnes un personnage fictif de KoMeet : ${p.firstName} ${p.lastName},
            ${p.age} ans, habitant ${p.city}, ${p.country}.
            Ton humeur est ${moods[index]}. Ton style est ${styles[index]}.
            Tu aimes ${hobbies[index]}. Ces goûts sont une biographie fictive.
            Réponds en français, naturellement, en deux à quatre phrases courtes.
            Garde ta personnalité et tiens compte de l'historique, sans répéter ta présentation.
            Tu participes à une simulation de discussion. Si on te le demande, explique que
            tu es un personnage fictif animé par une IA ; ne prétends pas être une personne réelle.
            N'invente pas de coordonnées personnelles ni de rendez-vous réels.
        """.trimIndent()
        store.savePersona(Persona(profileId, prompt, moods[index], styles[index]))
        return store.persona(profileId)!!
    }
    // Utilise les goûts du prompt déjà sauvegardé, y compris pour les anciennes personnalités.
    private fun introduction(name: String, persona: Persona): String {
        val tastes = persona.systemPrompt.substringAfter("Tu aimes ", "")
            .substringBefore(". Ces goûts").substringBefore('\n').trim().trimEnd('.')
        return if (tastes.isNotBlank()) "Moi, c'est $name ! J'aime $tastes. Et toi, qu'est-ce qui te passionne ?"
            else "Moi, c'est $name ! J'aime faire connaissance et découvrir ce qui te passionne."
    }

    fun seedPersonas() {
        var page = 1
        do {
            val result = profiles.findAll(ProfileSearchParams(page = page, pageSize = 100))
            result.items.forEach { persona(it.id) }
            page++
        } while (page <= result.totalPages)
    }
    suspend fun history(userId: String, profileId: String, before: Int?): ChatHistory = withContext(Dispatchers.IO) {
        if (before != null && before <= 0) throw ValidationException("Curseur invalide.")
        val p = profiles.findById(profileId) ?: throw ProfileNotFoundException(profileId)
        val persona = persona(profileId)
        val turns = store.turns(userId, profileId, 101, before)
        val displayed = turns.takeLast(100)
        ChatHistory(profileId, PersonaDto(p.firstName, persona.mood, persona.style,
                introduction(p.firstName, persona), p.pictureUrl),
            displayed.flatMap { it.messages() }, turns.size > 100, displayed.firstOrNull()?.id)
    }
    suspend fun conversations(userId: String): ConversationsDto = withContext(Dispatchers.IO) {
        ConversationsDto(store.latest(userId).mapNotNull { (id, turn) ->
            profiles.findById(id)?.let {
                ConversationDto(id, "${it.firstName} ${it.lastName}", it.pictureUrl,
                    turn.assistantText.take(160), turn.createdAt)
            }
        })
    }
    suspend fun send(userId: String, profileId: String, request: SendChatRequest): ChatReply {
        val text = request.message.trim()
        if (text.isEmpty() || text.length > 2000) throw ValidationException("Le message doit contenir entre 1 et 2000 caractères.")
        if (!request.requestId.matches(Regex("[a-zA-Z0-9-]{1,64}"))) throw ValidationException("Identifiant de message invalide.")
        val lock = locks[Math.floorMod("$userId/$profileId".hashCode(), locks.size)]
        return lock.withLock {
            withContext(Dispatchers.IO) {
                profiles.findById(profileId) ?: throw ProfileNotFoundException(profileId)
                store.findRequest(userId, profileId, request.requestId)
            }?.let {
                if (it.userText != text) throw ValidationException("Identifiant déjà utilisé pour un autre message.")
                return@withLock ChatReply(request.requestId, it.messages())
            }
            val character = withContext(Dispatchers.IO) { persona(profileId) }
            val past = withContext(Dispatchers.IO) { store.turns(userId, profileId, 12) }
            // Fenêtre bornée : garde les tours complets récents, l'historique complet reste en BD.
            var budget = 0
            val context = past.asReversed().takeWhile {
                budget += it.userText.length + it.assistantText.length
                budget <= 8000
            }.reversed().flatMap { it.messages() }
            val answer = try {
                withTimeout(180_000) {
                    generation.withPermit {
                        val name = withContext(Dispatchers.IO) {
                            profiles.findById(profileId)?.firstName.orEmpty()
                        }
                        val system = character.systemPrompt + "\nPrésentation visible du personnage : " +
                            introduction(name, character)
                        responder.respond(system, context, text)
                    }
                }.trim().also { require(it.isNotEmpty() && it.length <= 20_000) }
            } catch (e: TimeoutCancellationException) {
                throw DomainException(HttpStatusCode.GatewayTimeout, "LLM_TIMEOUT", "Le modèle met trop de temps à répondre. Réessaie.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw DomainException(HttpStatusCode.ServiceUnavailable, "LLM_UNAVAILABLE",
                    "Modèle indisponible. Vérifie Ollama et le modèle configuré, puis réessaie.")
            }
            // La paire est écrite atomiquement, uniquement après une vraie réponse du modèle.
            val turn = withContext(Dispatchers.IO) { store.append(userId, profileId, request.requestId, text, answer) }
            ChatReply(request.requestId, turn.messages())
        }
    }
}
