plugins {
    id("streamforge.android.library")
    id("streamforge.hilt")
    alias(libs.plugins.kotlin.serialization)
}

android { namespace = "com.streamforge.provider.impl" }

dependencies {
    api(project(":provider:api"))
    implementation(project(":core:network"))
    implementation(project(":core:db"))
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}

