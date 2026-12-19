// ============================================
// Сам себе Толян
// CARSGOONER ЛАБОРАТОРИЯ ТЕХНОЛОГИЙ 2027
//
// ТЕХНОЛОГИИ ДЛЯ ЖИЗНИ,
// ТЕХНОЛОГИИ ДЛЯ ЛЮДЕЙ.
// ============================================

plugins {

    // Основной плагин Android
    id("com.android.application") version "8.7.3" apply false

    // Язык программирования Kotlin
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false

    // Современный интерфейс Jetpack Compose
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false

    // Генерация кода для базы данных Room
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false

    // Сериализация данных для резервного копирования
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
}
