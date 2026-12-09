plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// A stable signing key is restored from CI secrets. Without it (local builds)
// Gradle falls back to the standard debug key. A stable key matters because
// Android refuses to update an app whose signature changed between builds.
val stableKeystore: File? = System.getenv("MERIDIAN_KEYSTORE")
    ?.let { file(it) }
    ?.takeIf { it.exists() }

android {
    namespace = "com.aryannayak.globalradio"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aryannayak.globalradio"
        minSdk = 24
        targetSdk = 35
        versionCode = 4
        versionName = "2.1.1"
    }

    signingConfigs {
        stableKeystore?.let { ks ->
            create("stable") {
                storeFile = ks
                storePassword = System.getenv("MERIDIAN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("MERIDIAN_KEY_ALIAS")
                keyPassword = System.getenv("MERIDIAN_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        getByName("debug") {
            stableKeystore?.let {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
        release {
            stableKeystore?.let {
                signingConfig = signingConfigs.getByName("stable")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")

    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.5.1")
    implementation("androidx.media3:media3-session:1.5.1")

    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
