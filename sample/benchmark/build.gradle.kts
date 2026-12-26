plugins {
    id("com.mikepenz.convention.android-application")
    id("com.mikepenz.convention.compose")
}

android {
    namespace = "com.mikepenz.markdown.benchmark"

    // CI uploads every module's lint SARIF under one category, which takes a single file: the one of :sample:android.
    lint { sarifReport = false }

    defaultConfig {
        applicationId = "com.mikepenz.markdown.benchmark"
        // Lets two builds sit side by side to compare them: -Pbenchmark.idSuffix=base
        providers.gradleProperty("benchmark.idSuffix").orNull?.let { applicationIdSuffix = ".$it" }
    }

    buildTypes {
        create("benchmark") {
            isMinifyEnabled = true
            // Keeps names readable in traces and call stack samples.
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
    }
}

dependencies {
    implementation(projects.multiplatformMarkdownRendererM3)
    implementation(baseLibs.androidx.compose.foundation)
    implementation(baseLibs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.profileinstaller)
}
