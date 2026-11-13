package fr.unica.miage.komeet.infrastructure.database

import org.jetbrains.exposed.sql.Table

object ChatPersonas : Table("ChatPersonaEntity") {
    val profileId = varchar("profileId", 128)
    val systemPrompt = text("systemPrompt")
    val mood = varchar("mood", 120)
    val style = varchar("style", 240)
    override val primaryKey = PrimaryKey(profileId)
}
object ChatTurns : Table("ChatTurnEntity") {
    val id = integer("id").autoIncrement()
    val userId = varchar("userId", 64)
    val profileId = varchar("profileId", 128)
    val requestId = varchar("requestId", 64)
    val userText = text("userText")
    val assistantText = text("assistantText")
    val createdAt = varchar("createdAt", 40)
    override val primaryKey = PrimaryKey(id)
    init {
        uniqueIndex(userId, profileId, requestId)
        index(false, userId, profileId, id)
    }
}
