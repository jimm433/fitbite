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

    // 發佈用的私人簽章由 Release workflow 從 GitHub Secret 解出來，透過環境變數傳進來，永遠不放進 repo。
    // PR 的 CI 沒有簽章，只確認正式版建得起來。
    val privateStore = System.getenv("FITBITE_KEYSTORE_FILE")?.let(::file)?.takeIf { it.isFile }
    if (privateStore != null) {
        signingConfigs.create("private") {
            storeFile = privateStore
            storePassword = System.getenv("FITBITE_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("FITBITE_KEY_ALIAS") ?: "fitbite"
            keyPassword = System.getenv("FITBITE_KEY_PASSWORD") ?: System.getenv("FITBITE_KEYSTORE_PASSWORD")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            // 套件名稱要和已經裝在手機上的一樣，才能直接覆蓋更新、保留資料；Firebase 登記的也是這個名稱。
            applicationIdSuffix = ".debug"
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("private")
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
                // 失敗時把原因寫進紀錄，不用另外下載報告。
                it.testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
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
    testImplementation(project(":core:mascot"))
    testImplementation(libs.junit)
    testImplementation(libs.androidx.glance.appwidget)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.androidx.compose.ui.test.junit4)
}
