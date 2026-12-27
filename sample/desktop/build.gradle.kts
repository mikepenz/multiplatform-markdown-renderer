import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    id("com.mikepenz.convention.kotlin-multiplatform")
    id("com.mikepenz.convention.compose")
    id("com.mikepenz.aboutlibraries.plugin")
    alias(baseLibs.plugins.composeHotreload)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":sample:shared"))
            implementation(baseLibs.jetbrains.compose.components.resources)
        }
        jvmMain.dependencies {
            implementation(baseLibs.jetbrains.compose.ui)
            implementation(baseLibs.jetbrains.compose.foundation)
            implementation(libs.ktor.client.java)
            implementation(baseLibs.kotlinx.coroutines.swing)
        }
    }
}

compose.desktop {
    application {
        mainClass = "com.mikepenz.markdown.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "com.mikepenz.markdown"
            packageVersion = "1.0.0"
        }
    }
}

compose.resources {
    packageOfResClass = "com.mikepenz.markdown.sample.desktop.resources"
}

aboutLibraries {
    export {
        exportVariant = "jvmMain"
        outputPath = file("src/commonMain/composeResources/files/aboutlibraries.json")
    }
    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
    }
}
