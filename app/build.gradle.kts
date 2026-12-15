import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

/**
 * Google harita seçeneği için isteğe bağlı anahtar. Sırayla: ortam değişkeni MAPS_API_KEY, local.properties.
 * Boşsa uygulama derlenir ve çalışır; yalnızca "Google Haritalar" seçeneği ekranda pasif görünür.
 */
val mapsApiKey: String = System.getenv("MAPS_API_KEY")?.takeIf { it.isNotBlank() }
    ?: Properties().let { props ->
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { props.load(it) }
        props.getProperty("MAPS_API_KEY", "")
    }.trim()

android {
    namespace = "com.hizliokumak.volkandrive"
    compileSdk = 35

    defaultConfig {
        // YER TUTUCU: Play'e yüklendikten sonra değiştirilemez. Yayından önce kesinleştirin.
        applicationId = "com.hizliokumak.volkandrive"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.13.1"
        manifestPlaceholders["MAPS_API_KEY"] = mapsApiKey
        buildConfigField("String", "MAPS_API_KEY", "\"$mapsApiKey\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // İmzalama yapılandırması bilerek yok: yayın anahtarı sizde olmalı (README, "Yayın").
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

ksp {
    // Veritabanı şemaları sürüm sürüm saklanır; ileride taşıma (migration) testi için gerekir.
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(project(":core"))

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    // Android Auto (Car App Library): yalnızca özet ekranı, bkz. docs/ANDROID_AUTO.md
    implementation(libs.androidx.car.app)

    // Harita: OpenStreetMap (anahtarsız) ve isteğe bağlı Google Haritalar
    implementation(libs.osmdroid)
    implementation(libs.maps.compose)
    implementation(libs.play.services.maps)

    testImplementation(libs.junit)
}
