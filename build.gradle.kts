buildscript {
    dependencies {
        constraints {
            // AGP 9.5.3 pulls in bcprov 1.80.2 (GHSA-9pwp-9qqc-pr26); raise it until AGP ships a fixed version.
            // The BouncyCastle modules must stay on matching versions, so bcpkix and bcutil are raised together.
            listOf("bcprov", "bcpkix", "bcutil").forEach { module ->
                classpath("org.bouncycastle:$module-jdk18on:1.86") {
                    because("GHSA-9pwp-9qqc-pr26: bcprov 1.80.2 (via AGP's sdk-common -> bcpkix) has a critical known problem")
                }
            }
        }
    }
}

plugins {
    alias(baseLibs.plugins.conventionPlugin)

    // this is necessary to avoid the plugins to be loaded multiple times in each subproject's classloader
    alias(baseLibs.plugins.androidApplication) apply false
    alias(baseLibs.plugins.androidLibrary) apply false
    alias(baseLibs.plugins.composeMultiplatform) apply false
    alias(baseLibs.plugins.composeCompiler) apply false
    alias(baseLibs.plugins.composeHotreload) apply false
    alias(baseLibs.plugins.kotlinMultiplatform) apply false
    alias(baseLibs.plugins.dokka)
    alias(baseLibs.plugins.aboutLibraries) apply false
    alias(baseLibs.plugins.mavenPublish) apply false
    alias(baseLibs.plugins.versionCatalogUpdate) apply false
    alias(baseLibs.plugins.tapmoc) apply false
    alias(baseLibs.plugins.paparazzi) apply false
}

allprojects {
    group = ext.get("GROUP")!!
    version = ext.get("VERSION_NAME")!!

    repositories {
        mavenLocal()
        mavenCentral()
        google()
    }
}
