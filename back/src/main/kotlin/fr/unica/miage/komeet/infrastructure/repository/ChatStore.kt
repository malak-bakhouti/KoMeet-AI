package fr.unica.miage.komeet.infrastructure.repository

import fr.unica.miage.komeet.application.chat.*
import fr.unica.miage.komeet.infrastructure.database.ChatPersonas
import fr.unica.miage.komeet.infrastructure.database.ChatTurns
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.less
import org.jetbrains.exposed.sql.transactions.transaction
import java.time.Instant

class ChatStore(private val db: Database) {
    fun persona(id: String): Persona? = transaction(db) {
        ChatPersonas.selectAll().where { ChatPersonas.profileId eq id }.singleOrNull()?.let {
            Persona(id, it[ChatPersonas.systemPrompt], it[ChatPersonas.mood], it[ChatPersonas.style])
        }
    }
    fun savePersona(p: Persona) = transaction(db) {
        ChatPersonas.insertIgnore {
            it[profileId] = p.profileId; it[systemPrompt] = p.systemPrompt
            it[mood] = p.mood; it[style] = p.style
        }; Unit
    }
    private fun ResultRow.turn() = ChatTurn(this[ChatTurns.id], this[ChatTurns.requestId],
        this[ChatTurns.userText], this[ChatTurns.assistantText], this[ChatTurns.createdAt])
    fun turns(user: String, profile: String, limit: Int = 101, before: Int? = null): List<ChatTurn> = transaction(db) {
        ChatTurns.selectAll().where {
            (ChatTurns.userId eq user) and (ChatTurns.profileId eq profile) and
                (if (before == null) Op.TRUE else ChatTurns.id less before)
        }.orderBy(ChatTurns.id, SortOrder.DESC).limit(limit).map { it.turn() }.reversed()
    }
    fun findRequest(user: String, profile: String, request: String): ChatTurn? = transaction(db) {
        ChatTurns.selectAll().where {
            (ChatTurns.userId eq user) and (ChatTurns.profileId eq profile) and (ChatTurns.requestId eq request)
        }.singleOrNull()?.turn()
    }
    fun append(user: String, profile: String, request: String, question: String, answer: String): ChatTurn = transaction(db) {
        val now = Instant.now().toString()
        val id = ChatTurns.insert {
            it[userId] = user; it[profileId] = profile; it[requestId] = request
            it[userText] = question; it[assistantText] = answer; it[createdAt] = now
        }[ChatTurns.id]
        ChatTurn(id, request, question, answer, now)
    }
    fun latest(user: String): List<Pair<String, ChatTurn>> = transaction(db) {
        ChatTurns.selectAll().where { ChatTurns.userId eq user }
            .orderBy(ChatTurns.id, SortOrder.DESC)
            .map { it[ChatTurns.profileId] to it.turn() }.distinctBy { it.first }
    }
}
