package com.devhelper.server

private val blockedTopics = listOf("malware", "ransomware", "ddos", "credit card number", "bomb")

fun guardrailViolation(message: String): String? {
    val lower = message.lowercase()
    val hit = blockedTopics.firstOrNull { it in lower } ?: return null
    return "I can't help with that request (it appears to involve \"$hit\")."
}