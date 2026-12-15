plugins {
    id("streamforge.android.library")
    id("streamforge.android.compose")
}

android { namespace = "com.streamforge.core.designsystem" }

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.tv.material)
    api(libs.coil.compose)
}

