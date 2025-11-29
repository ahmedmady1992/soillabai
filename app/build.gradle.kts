plugins {
    id("com.android.application")
    kotlin("android")
    kotlin("kapt")
    id("com.google.dagger.hilt.android")
    kotlin("plugin.serialization") // إضافة Serialization
    alias(libs.plugins.kotlin.compose)
}



android {
    namespace = "com.example.soillab"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.soillab"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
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

    kapt {
        correctErrorTypes = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.10"
    }

    packaging {
        resources {
            excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
        }
    }
}

dependencies {
    // --- (تعديل لتصحيح مكتبة Heatmaps فقط) ---
    // المكتبات الأساسية للخريطة
    implementation("com.google.android.gms:play-services-maps:18.2.0")
    implementation("com.google.maps.android:maps-compose:4.3.3")

    implementation("com.google.dagger:hilt-android:2.48")
    implementation(libs.firebase.crashlytics.buildtools)
    kapt("com.google.dagger:hilt-android-compiler:2.48")

    // للتكامل مع Navigation Compose
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")


    // 1. مكتبة التجميع (Clustering)
    implementation(libs.androidx.maps.compose.utils)

    implementation("com.google.maps.android:maps-utils-ktx:4.0.0")

    // 2. ❌ (تم الحذف) المكتبة القديمة التي تسبب التعارض
    // --- (نهاية التعديل) ---

    val lifecycle_version = "2.6.2"
    val coroutines_version = "1.8.1"
    val mpandroidchart_version = "3.1.0"
    val datastore_version = "1.1.0-alpha05"
    val core_version = "1.12.0"
    val material3_version = "1.3.1"
    val room_version = "2.6.1"

    implementation("androidx.core:core-ktx:$core_version")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:$lifecycle_version")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.compose.ui:ui:1.5.10")
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    implementation("androidx.compose.material3:material3:$material3_version")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:$coroutines_version")
    implementation("com.github.PhilJay:MPAndroidChart:$mpandroidchart_version")
    implementation("androidx.datastore:datastore-preferences:$datastore_version")
    implementation("androidx.room:room-runtime:$room_version")
    kapt("androidx.room:room-compiler:$room_version")
    implementation("androidx.room:room-ktx:$room_version")
    implementation("io.coil-kt:coil-compose:2.6.0")

    implementation("androidx.compose.material:material-icons-extended:1.6.8")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    implementation("org.jsoup:jsoup:1.16.2")
    implementation("androidx.navigation:navigation-compose:2.7.7")


    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.0")
    implementation("com.google.android.gms:play-services-location:21.3.0")
}