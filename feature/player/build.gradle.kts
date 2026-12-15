plugins { id("streamforge.android.feature") }

android { namespace = "com.streamforge.feature.player" }

dependencies {
    implementation(project(":core:player"))
    implementation(project(":core:db"))
    implementation(project(":provider:api"))
}

