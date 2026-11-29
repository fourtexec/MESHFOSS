plugins {
    // AGP 9 включает встроенную поддержку Kotlin, но явный KGP 2.4.21 нужен,
    // чтобы использовать актуальный стабильный компилятор, а не версию по
    // умолчанию. Версии объявлены один раз здесь и переиспользуются модулями.
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose.multiplatform) apply false
}
