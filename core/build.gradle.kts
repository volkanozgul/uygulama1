import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Saf Kotlin (Android bağımlılığı yok): yetki katmanı burada, bu yüzden JVM üzerinde hızlıca test edilir.
plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    testImplementation(libs.junit)
}

tasks.test {
    useJUnit()
}
