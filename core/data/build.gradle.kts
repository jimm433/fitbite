plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "app.fitbite.core.data"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        minSdk = 28
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(libs.androidx.datastore.preferences)
    testImplementation(libs.junit)
}
