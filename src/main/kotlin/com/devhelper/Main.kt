package com.devhelper

/**
 * Default entry point. Each lecture's example has its own `main` in its own package;
 * run one with -PmainClass, e.g.
 *
 *   ./gradlew run -PmainClass=com.devhelper.hello.HelloAgentKt
 *   ./gradlew run -PmainClass=com.devhelper.local.LocalAgentKt
 */
fun main() {
    println(
        """
        Dev Helper — Kotlin AI Agents with Koog (Koog 1.0.0)

        Run a specific example with -PmainClass, for example:
          ./gradlew run -PmainClass=com.devhelper.hello.HelloAgentKt   (OpenAI GPT-4o)
          ./gradlew run -PmainClass=com.devhelper.local.LocalAgentKt   (free local Ollama)

        See README.md for the full list per course section.
        """.trimIndent()
    )
}
