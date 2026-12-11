pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        gradlePluginPortal()
        mavenCentral()
    }
}

plugins {
    id("dev.kikugie.stonecutter") version "0.10.1"
}

stonecutter {
    create(rootProject) {
        // 1.18–1.21.11：混淆版本，使用 fabric-loom-remap
        version("1.18.2").buildscript("build-legacy.gradle.kts")
        version("1.19.2").buildscript("build-legacy.gradle.kts")
        version("1.19.4").buildscript("build-legacy.gradle.kts")
        version("1.20.1").buildscript("build-legacy.gradle.kts")
        version("1.20.4").buildscript("build-legacy.gradle.kts")
        version("1.20.6").buildscript("build-legacy.gradle.kts")
        version("1.21.1").buildscript("build-legacy.gradle.kts")
        version("1.21.4").buildscript("build-legacy.gradle.kts")
        version("1.21.5").buildscript("build-legacy.gradle.kts")
        version("1.21.11").buildscript("build-legacy.gradle.kts")
        // 26.4：官方未混淆版本，使用 build-modern.gradle.kts
        version("26.4").buildscript("build-modern.gradle.kts")
        vcsVersion = "1.20.4"
    }
}

rootProject.name = "adv-player-detector"
