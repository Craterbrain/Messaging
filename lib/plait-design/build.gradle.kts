// The shared PlaitOS look (~/Projects/plait-design), compiled from its source with this project's own Gradle, Kotlin and
// Compose, which are newer than the library's. PLAIT_DESIGN_SRC points elsewhere when it is not beside this project.
plugins {
    id("com.android.library")
    alias(libs.plugins.kotlin.compose)
}

val designSource = file(System.getenv("PLAIT_DESIGN_SRC") ?: rootDir.resolve("../plait-design").path)
    .resolve("design/src/main")
require(designSource.isDirectory) { "plait-design not found at $designSource (set PLAIT_DESIGN_SRC)" }

android {
    namespace = "app.plait.design"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }
    defaultConfig {
        minSdk = 36
    }
    buildFeatures {
        compose = true
    }
    sourceSets.getByName("main") {
        manifest.srcFile(designSource.resolve("AndroidManifest.xml"))
        java.setSrcDirs(listOf(designSource.resolve("java")))
        kotlin.setSrcDirs(listOf(designSource.resolve("java")))
        res.setSrcDirs(listOf(designSource.resolve("res")))
    }
}

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.material3)

    // What Compose brings in, at the versions the app uses: those are the ones verification-metadata.xml has checksums for
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.guava)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.core)

    constraints {
        implementation("androidx.annotation:annotation:1.11.0")
        implementation("androidx.annotation:annotation-experimental:1.5.1")
        implementation("androidx.navigationevent:navigationevent:1.1.1")
        implementation("androidx.navigationevent:navigationevent-compose:1.1.1")
        implementation("androidx.fragment:fragment:1.9.2")
        implementation("androidx.profileinstaller:profileinstaller:1.4.1")
        implementation("androidx.tracing:tracing:2.0.5")
    }
}
