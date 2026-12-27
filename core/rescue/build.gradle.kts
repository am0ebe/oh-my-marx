// 💾 appkit :rescue — a damaged database nvr costs th user their data (README.md i this dir = how 2 plug it in)
//   used by th app's settings.gradle.kts: include(":rescue") + projectDir ➡ this dir · versions = th app's libs catalog
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "appkit.rescue"
    compileSdk = 36
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true       // Robolectric: real SQLite on th build box
        unitTests.all { t ->
            t.maxHeapSize = "512m"
            t.testLogging { exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL }
            // small CI runners pass -PleanTest (as th apps do)
            if (project.hasProperty("leanTest")) t.jvmArgs("-XX:TieredStopAtLevel=1", "-XX:ReservedCodeCacheSize=64m", "-XX:+UseSerialGC")
        }
    }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    api(libs.room.runtime)               // = androidx.sqlite + coroutines · th kit itself uses no Room class
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}
