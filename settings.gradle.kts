pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        maven("https://maven.kikugie.dev/snapshots") { name = "KikuGie Snapshots" }
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("net.fabricmc.fabric-loom") version "1.19.7"
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    id("dev.kikugie.stonecutter") version "0.9.7"
}

stonecutter {
    create(rootProject) {
        // One jar per group of Minecraft versions that share the same code.
        // "26.1" covers 26.1, 26.1.1 and 26.1.2.
        versions("26.1", "26.2", "26.3", "26.4")
        vcsVersion = "26.1"
    }
}

rootProject.name = "sirius_ui"
