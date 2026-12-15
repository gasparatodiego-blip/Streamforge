plugins { id("streamforge.android.feature") }

android { namespace = "com.streamforge.feature.live" }

dependencies {
    implementation(project(":core:network"))
    implementation(project(":core:player"))
    implementation(project(":core:db"))
}

