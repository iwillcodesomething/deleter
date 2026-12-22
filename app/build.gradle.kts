import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    kotlin("android")
}

// Sürüm numarası CI'daki çalıştırma sırasından gelir; her APK bir öncekinin üstüne kurulur.
val surumKodu = (System.getenv("DELETER_SURUM_KODU") ?: "1").toInt()
// Etiketli sürümde (ör. v1.0.0) ad etiketten gelir; dal derlemeleri 0.1.<çalıştırma no>.
val surumAdi = System.getenv("DELETER_SURUM_ADI")?.removePrefix("v")?.takeIf { it.isNotBlank() } ?: "0.1.$surumKodu"

// İmza anahtarı repoda değil: CI çalışırken geçici klasöre açılır (bkz. .github/imza.sh).
val anahtarYolu = System.getenv("DELETER_KEYSTORE")?.takeIf { it.isNotBlank() }
val anahtarParolasi = System.getenv("DELETER_KEYSTORE_PAROLA")?.takeIf { it.isNotBlank() }
    ?: System.getenv("KEYSTORE_PAROLA")?.takeIf { it.isNotBlank() }

android {
    namespace = "io.github.iwillcodesomething.deleter"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.iwillcodesomething.deleter"
        minSdk = 29
        targetSdk = 34
        versionCode = surumKodu
        versionName = surumAdi
    }

    signingConfigs {
        if (anahtarYolu != null && anahtarParolasi != null) {
            create("imza") {
                storeFile = file(anahtarYolu)
                storePassword = anahtarParolasi
                keyAlias = "deleter"
                keyPassword = anahtarParolasi
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (anahtarYolu != null && anahtarParolasi != null) {
                signingConfig = signingConfigs.getByName("imza")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = true
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
        // CI'daki "Lint" adımı bulguları günlüğe yazar (bkz. .github/workflows/android.yml).
        textReport = true
        textOutput = file("stdout")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":motor"))
}
