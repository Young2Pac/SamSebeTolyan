// ============================================
// Сам себе Толян
// CARSGOONER ЛАБОРАТОРИЯ ТЕХНОЛОГИЙ 2027
//
// ТЕХНОЛОГИИ ДЛЯ ЖИЗНИ,
// ТЕХНОЛОГИИ ДЛЯ ЛЮДЕЙ.
// ============================================

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {

    namespace = "com.carsgooner.tolyan"

    compileSdk = 35

    defaultConfig {

        applicationId = "com.carsgooner.tolyan"

        // Минимальная версия Android 8.0
        minSdk = 26

        // Целевая версия Android 15
        targetSdk = 35

        // Версия приложения
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {

        debug {
            isMinifyEnabled = false
        }

        release {
            isMinifyEnabled = false
        }
    }

    // Настройки Java
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Настройки Kotlin
    kotlinOptions {
        jvmTarget = "17"
    }

    // Поддержка современного интерфейса
    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Настройки упаковки приложения
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {

    // ========================================
    // Основные библиотеки Android
    // ========================================

    implementation(
        "androidx.core:core-ktx:1.15.0"
    )

    implementation(
        "androidx.activity:activity-compose:1.9.3"
    )

    // ========================================
    // Управление состоянием приложения
    // ========================================

    implementation(
        "androidx.lifecycle:lifecycle-runtime-ktx:2.8.7"
    )

    implementation(
        "androidx.lifecycle:lifecycle-runtime-compose:2.8.7"
    )

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7"
    )

    implementation(
        "androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7"
    )

    // ========================================
    // Jetpack Compose
    // ========================================

    val composeBom = platform(
        "androidx.compose:compose-bom:2024.12.01"
    )

    implementation(composeBom)

    implementation("androidx.compose.ui:ui")

    implementation("androidx.compose.ui:ui-graphics")

    implementation("androidx.compose.ui:ui-text")

    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.compose.foundation:foundation")

    implementation("androidx.compose.animation:animation")

    // ========================================
    // Современный дизайн Material Design 3
    // ========================================

    implementation(
        "androidx.compose.material3:material3"
    )

    // Расширенный набор иконок
    implementation(
        "androidx.compose.material:material-icons-extended"
    )

    // ========================================
    // Складные смартфоны и планшеты
    // ========================================

    implementation(
        "androidx.window:window:1.3.0"
    )

    implementation(
        "androidx.compose.material3:material3-window-size-class"
    )

    implementation(
        "androidx.compose.material3.adaptive:adaptive:1.0.0"
    )

    implementation(
        "androidx.compose.material3.adaptive:adaptive-layout:1.0.0"
    )

    implementation(
        "androidx.compose.material3.adaptive:adaptive-navigation:1.0.0"
    )

    // ========================================
    // Навигация между экранами
    // ========================================

    implementation(
        "androidx.navigation:navigation-compose:2.8.5"
    )

    // ========================================
    // Локальная база данных Room
    // ========================================

    val roomVersion = "2.6.1"

    implementation(
        "androidx.room:room-runtime:$roomVersion"
    )

    implementation(
        "androidx.room:room-ktx:$roomVersion"
    )

    ksp(
        "androidx.room:room-compiler:$roomVersion"
    )

    // ========================================
    // Сохранение настроек приложения
    // ========================================

    implementation(
        "androidx.datastore:datastore-preferences:1.1.1"
    )

    // ========================================
    // Фотографии продуктов
    // ========================================

    implementation(
        "io.coil-kt:coil-compose:2.7.0"
    )

    implementation(
        "androidx.exifinterface:exifinterface:1.3.7"
    )

    // ========================================
    // Асинхронная работа
    // ========================================

    implementation(
        "org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0"
    )

    // ========================================
    // Резервное копирование и JSON
    // ========================================

    implementation(
        "org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3"
    )

    // ========================================
    // Экран запуска приложения
    // ========================================

    implementation(
        "androidx.core:core-splashscreen:1.0.1"
    )

    // ========================================
    // Инструменты отладки
    // ========================================

    debugImplementation(
        "androidx.compose.ui:ui-tooling"
    )
}
