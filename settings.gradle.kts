pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        kotlin("multiplatform") version "2.1.20"
        kotlin("android") version "2.1.20"
        kotlin("plugin.serialization") version "2.1.20"
        id("com.android.application") version "8.7.3"
        id("com.android.library") version "8.7.3"
        id("org.jetbrains.kotlin.plugin.compose") version "2.1.20"
        id("app.cash.sqldelight") version "2.0.2"
        id("com.google.dagger.hilt.android") version "2.52"
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "crypto_wallet"
include(":shared")
include(":iosApp")
include(":androidApp:app")