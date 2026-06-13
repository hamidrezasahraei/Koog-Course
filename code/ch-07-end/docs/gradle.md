# Gradle Version Catalogs
A version catalog (`gradle/libs.versions.toml`) centralizes dependency coordinates and versions.
Reference them in build scripts as `libs.some.library` or `libs.plugins.some.plugin`. Bumping a
version in one place updates every module that uses it.
