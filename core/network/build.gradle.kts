plugins {
    id("streamforge.android.library")
    id("streamforge.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "com.streamforge.core.network" }

dependencies {
    api(libs.okhttp)
    api(libs.retrofit)
    api(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
}

