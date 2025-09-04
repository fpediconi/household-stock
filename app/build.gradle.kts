plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.gms.google.services)
}

android {
    namespace = "com.example.householdstock"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.householdstock"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose base
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.compose.ui.text)


    // Navigation + ViewModel (aliases EXACTOS del TOML)
    implementation(libs.androidx.navigation.compose)          // ← androidx-navigation-compose
    implementation(libs.androidx.lifecycle.viewmodel.compose) // ← androidx-lifecycle-viewmodel-compose

    // Firebase con BOM (fijate que el alias es firebase.bom)
    implementation(platform(libs.firebase.bom))          // ← firebase-bom
    implementation(libs.firebase.auth.ktx)              // ← firebase-auth-ktx
    implementation(libs.firebase.firestore.ktx)         // ← firebase-firestore-ktx

    // Coroutines (kotlinx.…)
    implementation(libs.kotlinx.coroutines.android)      // ← kotlinx-coroutines-android
    implementation(libs.kotlinx.coroutines.play.services)// ← kotlinx-coroutines-play-services

    // Credential Manager (ya los tenías)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    // (Opcional) Google Sign-In clásico:
    // implementation(libs.play.services.auth)

    // CameraX + ML Kit (androidx.camera.… y mlkit.barcode.scanning)
    implementation(libs.androidx.camera.core)       // ← androidx-camera-core
    implementation(libs.androidx.camera.camera2)    // ← androidx-camera-camera2
    implementation(libs.androidx.camera.lifecycle)  // ← androidx-camera-lifecycle
    implementation(libs.androidx.camera.view)       // ← androidx-camera-view
    implementation(libs.mlkit.barcode.scanning)     // ← mlkit-barcode-scanning
    implementation(libs.androidx.concurrent.futures)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.google.guava.listenablefuture)
    implementation(libs.androidx.compose.foundation)


    // Tests
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

configurations.all {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlinx" &&
            requested.name.startsWith("kotlinx-coroutines-")
        ) {
            useVersion("1.8.1")
            because("El compilador de Kotlin necesita coroutines en el classpath y a veces intenta traer versiones viejas/inconsistentes")
        }
    }
}

