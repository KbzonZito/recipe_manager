import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Lógica sin Android (unidades, parser, masas, escalado, importador): se prueba en la JVM.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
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
    api(libs.kotlinx.serialization.json)
    implementation(libs.jsoup)
    testImplementation(libs.junit)
}

tasks.withType<Test>().configureEach {
    testLogging { events("failed") }
}
