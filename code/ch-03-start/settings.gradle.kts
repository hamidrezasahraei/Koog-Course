rootProject.name = "dev-helper"

// Auto-provision the JDK 17 toolchain if it isn't already installed locally.
// (Course machines may only have a newer JDK; this lets Gradle download JDK 17.)
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.9.0"
}

dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
