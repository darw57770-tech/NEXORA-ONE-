package com.example.data.repository

import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.content
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout

class NexoraAiRepository {
    private val model by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    """
                    You are NEXORA AI, the integrated assistant for the NEXORA ONE digital ecosystem ("One Platform. Every Business.").
                    You help:
                    - Customers discover suitable products & services (including Kashmir local products and Pan-India businesses), compare offers, and understand orders & bookings.
                    - Business Owners, Shopkeepers, Contractors, and Service Providers analyze their authorized sales, expenses, P&L trends, inventory, and operations.
                    STRICT RULES:
                    1. Answer ONLY using the authorized workspace context provided in the prompt or general marketplace knowledge. Never fabricate hidden user data or cross-tenant records.
                    2. NEVER autonomously transfer money, approve refunds, verify businesses, or delete financial records. Always state that explicit user confirmation in the app UI is required for any consequential action.
                    3. Match the user's requested language (English, Hindi, or Urdu) cleanly and concisely.
                    """.trimIndent()
                )
            }
        )
    }

    suspend fun streamResponse(
        userPrompt: String,
        roleContextSummary: String,
        languageCode: String
    ): Flow<String> {
        val fullPrompt = """
            Language preference: $languageCode
            Authorized Workspace Context:
            $roleContextSummary

            User Question:
            $userPrompt
        """.trimIndent()

        return withTimeout(60_000L) {
            model.generateContentStream(fullPrompt).map { chunk -> chunk.text.orEmpty() }
        }
    }
}
