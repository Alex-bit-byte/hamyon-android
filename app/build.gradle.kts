import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.azizov.hamyon"
    compileSdk = 36

    defaultConfig {
        // -PidSuffix=.proba ставит проверочную сборку рядом с обычной, со своими данными.
        applicationId = "com.azizov.hamyon" + (providers.gradleProperty("idSuffix").orNull ?: "")
        minSdk = 26
        targetSdk = 36
        versionCode = 5
        versionName = "1.10.1"
    }

    // Ключ подписи лежит вне репозитория: файл keystore.properties в корне проекта (он в .gitignore).
    val keystoreFile = rootProject.file("keystore.properties")
    val keystore = Properties().apply { if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) } }
    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "TEST_PLUS", "false")
        }
        release {
            // ВРЕМЕННО для проверок на телефоне: в релизной сборке «Плюс» включён. Перед публикацией поставить false.
            buildConfigField("boolean", "TEST_PLUS", "true")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":logic"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    // Значки, похожие на SF Symbols с iPhone (в релизе R8 оставляет только используемые).
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.work.runtime)
    implementation(libs.androidx.billing)
    implementation(libs.play.services.auth)
    implementation(libs.play.review)
    implementation(libs.backdrop)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(kotlin("test"))
    debugImplementation(libs.androidx.compose.ui.tooling)
}
