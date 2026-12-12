plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.igor.frosthome"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.igor.frosthome"
        minSdk = 26
        targetSdk = 34
        versionCode = 51
        versionName = "9.0.1"
    }

    // Chave fixa: assim cada APK novo do GitHub instala por cima do anterior
    // sem perder pastas, ordem e configurações.
    signingConfigs {
        getByName("debug") {
            storeFile = file("frosthome-debug.jks")
            storePassword = "frosthome"
            keyAlias = "frosthome"
            keyPassword = "frosthome"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        // Versão otimizada: R8 encolhe e otimiza o código, sem modo de depuração (bem mais rápida)
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
        // Igual à release, mas "depurável": o app Google só mostra o feed (Discover) em launchers
        // depuráveis ou do sistema. Um pouco mais lenta que a release — use só se quiser o feed.
        create("feed") {
            initWith(getByName("release"))
            isDebuggable = true
            matchingFallbacks += listOf("release")
            signingConfig = signingConfigs.getByName("debug")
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
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.compose.ui:ui")
    // Instala o Baseline Profile (pré-compilação) mesmo em APK instalado fora da Play Store
    implementation("androidx.profileinstaller:profileinstaller:1.3.1")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    // Login com Google (autorização para Drive/Gmail, sem senha na launcher)
    implementation("com.google.android.gms:play-services-auth:21.2.0")
}
