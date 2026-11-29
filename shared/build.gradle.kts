plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    // org.json на Android даёт платформа, на Linux — артефакт из :linux.
    compileOnly(libs.json)

    api(libs.retrofit)
    api(libs.retrofit.converter.gson)
    api(libs.gson)
    api(libs.okhttp)
    api(libs.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.json)
    testImplementation(libs.coroutines.core)
}

tasks.test {
    useJUnit()
    testLogging {
        events("failed")
    }
}
