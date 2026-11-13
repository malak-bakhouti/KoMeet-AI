package fr.unica.miage.komeet.api.chat

import fr.unica.miage.komeet.application.chat.*
import fr.unica.miage.komeet.domain.error.ValidationException
import fr.unica.miage.komeet.plugins.AUTH_JWT
import fr.unica.miage.komeet.plugins.getUserId
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.*

fun Route.chatRoutes(service: ChatService) {
    authenticate(AUTH_JWT) {
        route("/api/v1/conversations") {
            get { call.respond(service.conversations(call.getUserId())) }
            route("/{profileId}/messages") {
                get {
                    val raw = call.request.queryParameters["before"]
                    val before = raw?.toIntOrNull()
                    if (raw != null && before == null) throw ValidationException("Curseur invalide.")
                    call.respond(service.history(call.getUserId(), call.parameters["profileId"] ?: "", before))
                }
                post {
                    call.respond(service.send(call.getUserId(), call.parameters["profileId"] ?: "", call.receive<SendChatRequest>()))
                }
            }
        }
    }
}
