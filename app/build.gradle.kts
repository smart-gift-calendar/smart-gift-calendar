plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.app.cash.paparazzi)
}

android {
    namespace = "com.smartgiftcalendar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.smartgiftcalendar.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

ksp {
    // Room schema JSON, kept in version control because exportSchema is enabled.
    arg("room.schemaLocation", "$projectDir/schemas")
}

// Paparazzi records and verifies by running testDebugUnitTest itself, so the screenshot test class is
// excluded only for plain unit test runs; the record/verify tasks still run it.
gradle.taskGraph.whenReady {
    val paparazziRun = allTasks.any {
        it.name == "recordPaparazziDebug" || it.name == "verifyPaparazziDebug"
    }
    if (!paparazziRun) {
        tasks.withType<Test>().configureEach {
            if (name == "testDebugUnitTest") {
                filter { excludeTestsMatching("com.smartgiftcalendar.app.ScreenshotTests") }
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    debugImplementation(libs.androidx.ui.tooling)
    testImplementation(libs.junit)
}
