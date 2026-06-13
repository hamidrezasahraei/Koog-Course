plugins {
    alias(libs.plugins.kotlin.jvm)
    // Section 3+: generates KSerializer for @Serializable data classes (structured output).
    alias(libs.plugins.kotlin.serialization)
    application
}

group = "ai.koog.course"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    // Section 2+: the Koog umbrella artifact (agents, tools, graph DSL, clients, ...).
    implementation(libs.koog.agents)
    // Section 2: one-line convenience executors (simpleOpenAIExecutor / simpleOllamaAIExecutor).
    implementation(libs.koog.executor.llms.all)
    // Section 6: vector storage for RAG + semantic memory.
    implementation(libs.koog.rag.vector)
    // Section 7: MCP client integration (beta module — see API note in McpAgent.kt).
    implementation(libs.koog.agents.mcp)
    // Section 8: Koog Ktor server plugin.
    implementation(libs.koog.ktor)
    // Section 8: Ktor server + logging backend.
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.netty)
    implementation(libs.ktor.server.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
    implementation(libs.logback.classic)
    testImplementation(kotlin("test"))
}

// JDK 17 toolchain – Gradle will provision it if the machine only has a newer JDK.
kotlin {
    jvmToolchain(17)
}

application {
    // Default entry point; override any example main with -PmainClass=...
    //   ./gradlew run -PmainClass=com.devhelper.HelloAgentKt
    mainClass.set(providers.gradleProperty("mainClass").orElse("com.devhelper.MainKt"))
}

tasks.test {
    useJUnitPlatform()
}
