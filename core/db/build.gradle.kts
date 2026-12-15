plugins {
    id("streamforge.android.library")
    id("streamforge.hilt")
    alias(libs.plugins.room)
}

android { namespace = "com.streamforge.core.db" }

room { schemaDirectory("$projectDir/schemas") }

dependencies {
    api(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    api(libs.androidx.datastore.preferences)
}

