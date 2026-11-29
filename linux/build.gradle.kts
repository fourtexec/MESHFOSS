import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)

    implementation(libs.json)
    implementation(libs.coroutines.core)
    implementation(libs.zxing)
}

compose.desktop {
    application {
        mainClass = "ru.mesh.foss.linux.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Deb, TargetFormat.Rpm)
            packageName = "meshfoss"
            packageVersion = "2.7.2"
            description = "MESHFOSS — свободный клиент МЭШ для Linux"
            vendor = "MESHFOSS Contributors"

            linux {
                iconFile.set(project.file("src/main/resources/icon.png"))
                menuGroup = "Education"
                appCategory = "Education"
            }
        }
    }
}
