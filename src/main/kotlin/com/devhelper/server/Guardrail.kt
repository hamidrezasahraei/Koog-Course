package com.devhelper.server

/**
 * Section 8 — a minimal input guardrail (content moderation).
 *
 * Real systems use a moderation model (Koog exposes `PromptExecutor.moderate(...)` and
 * `nodeLLMModerateText`); for an offline, deterministic course demo we use a tiny keyword check.
 * Returns a refusal string if the input should be blocked, or null if it's allowed through.
 */
private val blockedTopics = listOf("malware", "ransomware", "ddos", "credit card number", "bomb")

fun guardrailViolation(message: String): String? {
    val lower = message.lowercase()
    val hit = blockedTopics.firstOrNull { it in lower } ?: return null
    return "I can't help with that request (it appears to involve \"$hit\")."
}
