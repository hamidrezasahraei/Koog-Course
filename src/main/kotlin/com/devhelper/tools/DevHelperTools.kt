package com.devhelper.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet

/**
 * Section 4 — a ToolSet: a plain class whose @Tool-annotated methods become tools the LLM
 * can call. @LLMDescription text is what the model reads to decide when/how to use each tool
 * and each parameter, so write it for the model, not for humans.
 *
 * Implementing [ToolSet] lets us register the whole class at once (see ToolAgent).
 */
class DevHelperTools : ToolSet {

    @Tool
    @LLMDescription("Evaluate a simple arithmetic expression (supports + - * / and parentheses) and return the numeric result.")
    fun calculator(
        @LLMDescription("The arithmetic expression, e.g. '2 + 3 * (4 - 1)'.") expr: String,
    ): String {
        // The println lets us *see* on camera which tool ran and on which thread —
        // handy for the parallel-tool-calls demo.
        println("  [tool] calculator(\"$expr\") on ${Thread.currentThread().name}")
        return try {
            val value = Calc(expr.replace(" ", "")).result()
            // Drop a trailing .0 for clean integer-looking answers.
            if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
        } catch (e: Exception) {
            "Could not evaluate '$expr': ${e.message}"
        }
    }

    @Tool
    @LLMDescription("Count the number of words in the given text.")
    fun wordCount(
        @LLMDescription("The text whose words should be counted.") text: String,
    ): String {
        println("  [tool] wordCount(...) on ${Thread.currentThread().name}")
        val count = text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
        return "$count words"
    }

    @Tool
    @LLMDescription("Look up developer documentation for a topic and return a short summary.")
    fun lookupDocs(
        @LLMDescription("The topic or query to look up, e.g. 'kotlin coroutines'.") query: String,
    ): String {
        println("  [tool] lookupDocs(\"$query\") on ${Thread.currentThread().name}")
        val q = query.lowercase()
        return when {
            // Simulated transient outage — we MODEL failure by RETURNING an error string,
            // not by throwing. (A thrown @Tool is captured as a Failure result anyway, but the
            // return-a-value convention keeps tool contracts explicit.)
            "down" in q || "outage" in q ->
                "ERROR: documentation service is unavailable for '$query'. Try again later."
            "coroutine" in q ->
                "Coroutines are Kotlin's lightweight concurrency. `suspend` functions can pause " +
                        "without blocking a thread; launch them with `launch`/`async` in a CoroutineScope."
            "koog" in q ->
                "Koog is a JetBrains JVM framework for building LLM agents: executors, tools, " +
                        "graph strategies, RAG, memory, MCP, and a Ktor plugin."
            else -> ""   // no docs found for this topic — an honest empty result (NOT error(...))
        }
    }
}

/** Tiny recursive-descent evaluator for the calculator tool (members can recurse freely). */
private class Calc(private val s: String) {
    private var i = 0
    fun result(): Double = expr().also { require(i == s.length) { "unexpected '${s.substring(i)}'" } }
    private fun expr(): Double {
        var v = term()
        while (i < s.length && (s[i] == '+' || s[i] == '-')) {
            val op = s[i++]; val r = term(); v = if (op == '+') v + r else v - r
        }
        return v
    }
    private fun term(): Double {
        var v = factor()
        while (i < s.length && (s[i] == '*' || s[i] == '/')) {
            val op = s[i++]; val r = factor(); v = if (op == '*') v * r else v / r
        }
        return v
    }
    private fun factor(): Double {
        if (i < s.length && s[i] == '(') {
            i++; val v = expr(); if (i < s.length && s[i] == ')') i++; return v
        }
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
        require(i > start) { "expected a number at position $i" }
        return s.substring(start, i).toDouble()
    }
}
