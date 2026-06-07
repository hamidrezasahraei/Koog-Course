plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

group = "ai.koog.course"
version = "0.1.0"

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test"))
}

// JDK 17 toolchain – Gradle will provision it if the machine only has a newer JDK.
kotlin {
    jvmToolchain(17)
}

application {
    // Section 1 entry point. Later sections add more runnable mains and switch this.
    mainClass.set("com.devhelper.MainKt")
}

tasks.test {
    useJUnitPlatform()
}
