plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.fitbite"
    // Compose BOM 2026.12 與 core 1.19 需要以 API 37.1 編譯；targetSdk 仍維持 36。
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "app.fitbite"
        minSdk = 28
        targetSdk = 36
        // CI 以 GitHub Actions 的執行編號當版本號，確保新版能覆蓋舊版。
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "0.1.${System.getenv("GITHUB_RUN_NUMBER") ?: "0"}"
    }

    signingConfigs {
        // 固定簽章：讓每次發佈的 APK 都能直接覆蓋安裝更新。
        getByName("debug") {
            // 發佈用的私人簽章由 Release workflow 從 GitHub Secret 解出來，透過環境變數傳進來，
            // 永遠不放進 repo。沒有設定時（PR 的 CI、本機）才退回 repo 裡的開發用 debug 金鑰。
            val privateStore = System.getenv("FITBITE_KEYSTORE_FILE")?.let(::file)?.takeIf { it.isFile }
            if (privateStore != null) {
                storeFile = privateStore
                storePassword = System.getenv("FITBITE_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("FITBITE_KEY_ALIAS") ?: "fitbite"
                keyPassword = System.getenv("FITBITE_KEY_PASSWORD") ?: System.getenv("FITBITE_KEYSTORE_PASSWORD")
            } else {
                storeFile = file("debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                // 有設 SCREENS_DIR 時才輸出畫面截圖，平常只確認畫得出來。
                System.getenv("SCREENS_DIR")?.let { dir ->
                    it.systemProperty("roborazzi.test.record", "true")
                    it.systemProperty("screens.dir", dir)
                }
            }
        }
    }
}

dependencies {
    implementation(project(":core:designsystem"))
    implementation(project(":feature:dashboard"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:search"))
    implementation(project(":feature:diary"))
    implementation(project(":feature:planner"))
    implementation(project(":feature:profile"))
    implementation(project(":feature:widget"))
    implementation(project(":feature:reminder"))
    implementation(project(":feature:health"))
    implementation(project(":feature:friends"))
    implementation(project(":core:data"))
    implementation(project(":core:domain"))
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.material.icons.core)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
