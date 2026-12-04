rootProject.name = "multiplatform-markdown-renderer-root"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()
        mavenLocal()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://oss.sonatype.org/content/repositories/snapshots")
        mavenLocal()
    }

    versionCatalogs {
        create("baseLibs") {
            from("com.mikepenz:version-catalog:0.25.1")
        }
    }
}

include(":multiplatform-markdown-renderer")
include(":multiplatform-markdown-renderer-m2")
include(":multiplatform-markdown-renderer-m3")
include(":multiplatform-markdown-renderer-coil2")
include(":multiplatform-markdown-renderer-coil3")
include(":multiplatform-markdown-renderer-code")

include(":sample:shared")
include(":sample:android")
include(":sample:desktop")
include(":sample:web")
