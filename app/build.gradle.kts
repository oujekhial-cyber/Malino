import java.util.Properties
import java.security.MessageDigest

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

android {
    namespace = "ir.kharjyar.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ir.kharjyar.app"
        // Android 12 (API 31) and newer.
        minSdk = 31
        targetSdk = 35
        versionCode = 13
        versionName = "1.0.12"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // فقط معماری گوشی‌های واقعی؛ x86 مخصوص شبیه‌ساز است و حدود ۷ مگابایت
        // کتابخانه بومی بی‌مصرف به APK اضافه می‌کرد.
        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
        // فقط منابع زبان‌های مورد استفاده نگه داشته می‌شوند
        resourceConfigurations += listOf("fa", "en")
    }

    /**
     * امضای نسخه انتشار.
     *
     * کلید هرگز داخل مخزن نگهداری نمی‌شود. مسیر و رمزها از این منابع خوانده می‌شوند
     * (به همین ترتیب اولویت):
     *   ۱) فایل local.properties  ← برای ساخت روی کامپیوتر شخصی
     *   ۲) متغیرهای محیطی         ← برای ساخت در CI
     * اگر هیچ‌کدام نبود، امضای انتشار غیرفعال می‌شود و ساخت debug مثل قبل کار می‌کند.
     */
    val keystoreProps = Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    fun secret(key: String, env: String): String? =
        (keystoreProps.getProperty(key) ?: System.getenv(env))?.takeIf { it.isNotBlank() }

    val storeFilePath = secret("kharjyar.storeFile", "KEYSTORE_FILE")
    val storePw = secret("kharjyar.storePassword", "KEYSTORE_PASSWORD")
    val keyAliasName = secret("kharjyar.keyAlias", "KEY_ALIAS")
    val keyPw = secret("kharjyar.keyPassword", "KEY_PASSWORD")
    val hasOwnKey = storeFilePath != null && storePw != null &&
        keyAliasName != null && keyPw != null && file(storeFilePath).exists()

    // کلید عمومی فقط برای ساخت آزمایشی است؛ انتشار رسمی باید با Secret اختصاصی امضا شود.
    val fallbackKey = rootProject.file("signing/kharjyar-fallback.p12")
    val useFallback = !hasOwnKey && fallbackKey.exists()

    signingConfigs {
        create("release") {
            if (hasOwnKey) {
                storeFile = file(storeFilePath!!)
                storePassword = storePw
                keyAlias = keyAliasName
                keyPassword = keyPw
            } else if (useFallback) {
                storeFile = fallbackKey
                storePassword = "kharjyar"
                keyAlias = "kharjyar"
                keyPassword = "kharjyar"
            }
            // هر سه طرح امضا: v1 برای سازگاری، v2/v3 برای تأیید سریع‌تر سیستم
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }

    val hasSigning = hasOwnKey || useFallback

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            resValue("string", "app_label", "خرج‌یار")
        }
        release {
            if (hasSigning) signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            resValue("string", "app_label", "خرج‌یار")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    sourceSets.getByName("main").assets.srcDir(layout.buildDirectory.dir("generated/vosk-assets"))
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
    testOptions {
        unitTests {
            isReturnDefaultValues = true
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(project(":persian-commands"))
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.fragment.ktx)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.biometric)
    implementation(libs.sqlcipher)
    implementation(libs.androidx.sqlite.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    // دوربین + تشخیص متن روی خود گوشی (مدل داخل APK است و اینترنت نمی‌خواهد)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.mlkit.text.recognition)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.kotlinx.serialization.json)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.espresso)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.room.testing)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// The APK must never silently ship without its offline Persian model.
val verifyVoskModel by tasks.registering {
    val archive = layout.buildDirectory.file("generated/vosk-assets/vosk-fa-0.42.zip")
    inputs.file(archive).optional()
    doLast {
        val file = archive.get().asFile
        require(file.isFile) { "Persian Vosk model is missing; run scripts/prepare_vosk_model.py before building." }
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(65536)
            while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
        }
        val hash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 255) }
        require(hash == "977cb5faa538f3a835ccfd35f5f6d8284b5c450b89c700b9bd4736b66536ad46") { "Vosk model checksum mismatch" }
    }
}
tasks.named("preBuild").configure { dependsOn(verifyVoskModel) }
