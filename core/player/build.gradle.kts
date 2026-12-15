plugins {
    id("streamforge.android.library")
    id("streamforge.hilt")
}

android {
    namespace = "com.streamforge.core.player"
    // Molte API Media3 sono @UnstableApi: è un controllo di lint, non un errore di compilazione.
    lint { disable += "UnsafeOptInUsageError" }
    // android.util.Log & co. restituiscono valori di default nei test JVM invece di lanciare eccezioni.
    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    implementation(project(":core:network"))
    implementation(project(":core:db"))
    implementation(project(":provider:api"))
    api(libs.media3.exoplayer)
    api(libs.media3.exoplayer.hls)
    api(libs.media3.ui)
    implementation(libs.media3.datasource.okhttp)

    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
}
