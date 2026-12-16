plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "app.birthdaycalendar"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "app.birthdaycalendar"
        minSdk = 31
        targetSdk = 37
        versionCode = 2
        versionName = "1.0"
    }

    // The key lives outside the project (see ~/.gradle/gradle.properties). Every future release must be
    // signed with it: Android refuses an update signed with a different key.
    signingConfigs {
        create("release") {
            storeFile = providers.gradleProperty("WISHDAY_STORE_FILE").orNull?.let(::file)
            storePassword = providers.gradleProperty("WISHDAY_STORE_PASSWORD").orNull
            keyAlias = providers.gradleProperty("WISHDAY_KEY_ALIAS").orNull
            keyPassword = providers.gradleProperty("WISHDAY_KEY_PASSWORD").orNull
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.webkit)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
