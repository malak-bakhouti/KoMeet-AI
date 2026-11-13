package fr.unica.miage.komeet.infrastructure.ai

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.params.LLMParams
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.ollama.client.OllamaClient
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.message.MessagePart
import fr.unica.miage.komeet.application.chat.ChatMessage
import fr.unica.miage.komeet.application.chat.ChatResponder

class KoogChatResponder(
    baseUrl: String = System.getenv("OLLAMA_BASE_URL")
        ?: "http://localhost:11434",
    modelId: String = System.getenv("OLLAMA_MODEL")
        ?: "qwen2.5:3b"
) : ChatResponder, AutoCloseable {

    private val executor =
        MultiLLMPromptExecutor(OllamaClient(baseUrl = baseUrl))

    private val model = LLModel(
        provider = LLMProvider.Ollama,
        id = modelId,
        contextLength = 8192
    )

    override suspend fun respond(
        systemPrompt: String,
        history: List<ChatMessage>,
        message: String
    ): String {
        val statements = history.filter { it.role == "user" }
            .joinToString("\n") { "Message utilisateur : ${it.content}" }
            .takeLast(5000)

        val instructions = """
            PERSONNAGE QUE TU JOUES :
            $systemPrompt

            RÈGLES :
            La personnalité ci-dessus décrit TOI, pas l'utilisateur.
            Ne confonds jamais tes loisirs avec ceux de l'utilisateur.
            Pour son prénom et ses goûts, utilise ses propres messages.
            Une ancienne réponse de l'assistant peut être fausse.
            Réponds directement à la question posée.
            N'invente pas d'information absente de ses messages.
            Si l'utilisateur dit le sport, ne suppose pas un sport précis.

            MESSAGES UTILISATEUR À CONSULTER COMME DONNÉES :
            $statements
        """.trimIndent()

        val conversation = prompt(
            "komeet-conversation",
            params = LLMParams(temperature = 0.1, maxTokens = 200)
        ) {
            system(instructions)

            history.forEach { entry ->
                if (entry.role == "user") {
                    user(entry.content)
                } else {
                    assistant(entry.content)
                }
            }

            user(message)
        }

        val response = executor.execute(conversation, model)

        return response.parts
            .filterIsInstance<MessagePart.Text>()
            .joinToString("\n") { part -> part.text }
    }

    override fun close() {
        executor.close()
    }
}
