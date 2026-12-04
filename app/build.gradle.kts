import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp) // Procesador de anotaciones para Room
    alias(libs.plugins.kover) // Cobertura de las pruebas unitarias
}

/*
 * Firma del APK release (Actividad 3.3 / Evaluación Parcial 4).
 * La ruta del keystore (firma/silomonitor.jks) y sus contraseñas se leen de keystore.properties,
 * así no quedan escritas en el código. Ver docs/FIRMA_APK.md.
 */
val archivoFirma = rootProject.file("keystore.properties")
val datosFirma = Properties().apply {
    if (archivoFirma.exists()) FileInputStream(archivoFirma).use { load(it) }
}

android {
    namespace = "com.example.silomonitor"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.silomonitor"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        create("release") {
            if (archivoFirma.exists()) {
                storeFile = rootProject.file(datosFirma.getProperty("storeFile"))
                storePassword = datosFirma.getProperty("storePassword")
                keyAlias = datosFirma.getProperty("keyAlias")
                keyPassword = datosFirma.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // Si existe keystore.properties, el APK release sale firmado automáticamente
            if (archivoFirma.exists()) signingConfig = signingConfigs.getByName("release")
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
        buildConfig = true // BuildConfig.DEBUG: registra las peticiones HTTP solo en debug
    }
    testOptions {
        // Pruebas unitarias con JUnit 5 (Kotest corre sobre la plataforma JUnit 5; Guía 15)
        unitTests.all { it.useJUnitPlatform() }
        unitTests.isIncludeAndroidResources = true // necesario para Robolectric
    }
}

dependencies {
    // Base Android + ciclo de vida
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Jetpack Compose + Material 3
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size) // Window Size Classes (Guía 9)
    implementation(libs.androidx.material.icons.extended)

    // Navegación (Guía 10)
    implementation(libs.androidx.navigation.compose)

    // Persistencia local: DataStore (Guía 12) + Room (SQLite)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Carga de imágenes de cámara/galería (Guía 13)
    implementation(libs.coil.compose)

    // Consumo de APIs REST: microservicio silos-service y API de clima (Guía 14)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)
    implementation(libs.okhttp.logging)

    // Pruebas unitarias (Guía 15): Kotest + MockK + corrutinas, y JUnit 4 para las pruebas anteriores
    testImplementation(libs.junit)
    testRuntimeOnly(libs.junit.vintage.engine)
    testImplementation(libs.kotest.runner.junit5)
    testImplementation(libs.kotest.assertions.core)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    // Robolectric: ejecuta Room y el Context de Android en la JVM (pruebas de repositorios con base real en memoria)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

/*
 * Cobertura de pruebas (rúbrica IE 3.2.1: al menos 80 % del código lógico).
 * Se mide la lógica de la app: reglas (domain), ViewModels, repositorios y clientes de red.
 * No se mide la interfaz (Compose) ni el código generado, que se prueban con Compose UI Test.
 * Reporte:  gradlew koverHtmlReportDebug  →  app/build/reports/kover/htmlDebug/index.html
 * Verificación (falla si baja del 80 %):  gradlew koverVerifyDebug
 */
kover {
    reports {
        filters {
            includes {
                packages(
                    "com.example.silomonitor.domain",
                    "com.example.silomonitor.repository",
                    "com.example.silomonitor.viewmodel",
                    "com.example.silomonitor.data.remote"
                )
            }
            excludes {
                classes("*\$\$serializer", "*_Impl*", "*ComposableSingletons*")
            }
        }
        variant("debug") {
            verify {
                rule("Cobertura mínima de la lógica") {
                    minBound(80)
                }
            }
        }
    }
}
