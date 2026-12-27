plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.arnodenhond.batterylimiter.shared"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 29
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api(libs.activity)
    implementation(libs.core)
    implementation(libs.lifecycle.runtime)
    implementation(libs.datastore)
    api(libs.coroutines)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.junit)
    androidTestImplementation(libs.android.junit)
    androidTestImplementation(libs.runner)
}
