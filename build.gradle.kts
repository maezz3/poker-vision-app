// Корневой build-файл: подключаем плагины без применения к корневому проекту.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
