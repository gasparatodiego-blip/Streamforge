plugins { id("streamforge.android.feature") }

android {
    namespace = "com.streamforge.feature.player"
    lint { disable += "UnsafeOptInUsageError" }
}

dependencies {
    implementation(project(":core:player"))
    implementation(project(":core:db"))
    implementation(project(":provider:api"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
}
