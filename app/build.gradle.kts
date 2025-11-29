plugins {
    id("com.android.application")
    kotlin("android")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
    kotlin("plugin.serialization") // إضافة Serialization
    alias(libs.plugins.kotlin.compose)
    id("kotlin-parcelize")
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
            isMinifyEnabled = true
            isShrinkResources = true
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

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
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

    implementation(libs.hilt.android)
    implementation(libs.firebase.crashlytics.buildtools)
    ksp(libs.hilt.compiler)

    // للتكامل مع Navigation Compose
    implementation("androidx.hilt:hilt-navigation-compose:1.1.0")


    // 1. مكتبة التجميع (Clustering)
    implementation(libs.androidx.maps.compose.utils)

    implementation("com.google.maps.android:maps-utils-ktx:4.0.0")

    // 2. ❌ (تم الحذف) المكتبة القديمة التي تسبب التعارض
    // --- (نهاية التعديل) ---

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.ui)
    implementation("com.google.accompanist:accompanist-permissions:0.34.0")
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.mpandroidchart)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    implementation("io.coil-kt:coil-compose:2.6.0")

    implementation("androidx.compose.material:material-icons-extended:1.6.8")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    implementation("org.jsoup:jsoup:1.16.2")
    implementation(libs.androidx.navigation.compose)
    implementation("androidx.navigation:navigation-compose:2.8.0-beta01") // Use a version that supports type safety
    implementation("androidx.media3:media3-exoplayer:1.2.0")
    implementation("androidx.media3:media3-ui:1.2.0")


    implementation(libs.kotlinx.serialization.json)
    implementation(libs.play.services.location)

    // Paging 3
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)
    implementation("com.google.android.gms:play-services-ads:23.0.0")
    
    // Testing
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
}
