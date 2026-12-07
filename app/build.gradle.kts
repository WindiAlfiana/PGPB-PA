plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.example.jogjavista"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.jogjavista"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner =
            "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    // Mengaktifkan ViewBinding
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)

    // Versi Material Design yang diperbarui
    implementation("com.google.android.material:material:1.14.0")

    // Retrofit & Converter Gson untuk REST API
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")

    // ---> TAMBAHKAN BARIS INI UNTUK OKHTTP <---
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Google Play Services Location
    implementation("com.google.android.gms:play-services-location:21.3.0")

    // RecyclerView
    implementation("androidx.recyclerview:recyclerview:1.4.0")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}