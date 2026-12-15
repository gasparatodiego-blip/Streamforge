plugins {
    id("streamforge.android.library")
    id("streamforge.hilt")
}

android {
    namespace = "com.streamforge.core.player"
    // Molte API Media3 sono @UnstableApi: è un controllo di lint, non un errore di compilazione.
    lint { disable += "UnsafeOptInUsageError" }
}

dependencies {
    implementation(project(":core:network"))
    implementation(project(":provider:api"))
    api(libs.media3.exoplayer)
    api(libs.media3.exoplayer.hls)
    api(libs.media3.ui)
    implementation(libs.media3.datasource.okhttp)
}
