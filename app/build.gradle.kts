plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

val revision = providers.exec { commandLine("git", "rev-parse", "--short=10", "HEAD"); isIgnoreExitValue = true }
    .standardOutput.asText.map { it.trim().ifEmpty { "unknown" } }
// The commit date, not the clock, so the same revision always builds the same APK.
val revisionDate = providers.exec { commandLine("git", "log", "-1", "--format=%cs"); isIgnoreExitValue = true }
    .standardOutput.asText.map { it.trim().ifEmpty { "unknown" } }

android {
    namespace = "com.goreecloud.litebrowser"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.goreecloud.litebrowser"
        minSdk = 28
        targetSdk = 36
        versionCode = 8
        versionName = "0.1.0-dev.8"
        buildConfigField("String", "REVISION", "\"${revision.get()}\"")
        buildConfigField("String", "REVISION_DATE", "\"${revisionDate.get()}\"")
        buildConfigField("String", "CHANNEL", "\"Development\"")
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildTypes {
        release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt")) }
        // The release code with a throwaway key and its own package name, for trying on a phone.
        create("preview") {
            initWith(getByName("release"))
            applicationIdSuffix = ".preview"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            buildConfigField("String", "CHANNEL", "\"Preview\"")
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    lint { warningsAsErrors = false; abortOnError = true }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation(project(":core"))
    implementation("com.goreecloud.ui:gc-ui-compose:1.3.0")
    implementation("androidx.activity:activity-compose:1.12.3")
    implementation("androidx.compose.ui:ui:1.13.0")
    implementation("androidx.compose.foundation:foundation:1.13.0")
    implementation("androidx.compose.material3:material3:1.5.0")
    implementation("androidx.webkit:webkit:1.18.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
}
