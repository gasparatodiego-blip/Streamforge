plugins { id("streamforge.android.feature") }

android { namespace = "com.streamforge.feature.catalog" }

dependencies {
    implementation(project(":core:network"))
    implementation(project(":core:db"))
}

