plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    id("jacoco")
}

jacoco {
    toolVersion = "0.8.10"
}

android {
    namespace = "com.jefflabonte.versa_hud"
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.jefflabonte.versa_hud"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
            enableAndroidTestCoverage = true
        }
        release {
            isMinifyEnabled = false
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

    buildFeatures {
        compose = true
    }

    sourceSets {
        getByName("androidTest") {
            assets.directories.add("$projectDir/schemas")
        }
    }

    testOptions {
        unitTests {
            isReturnDefaultValues = true
            all {
                it.useJUnitPlatform()
            }
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.javax.inject)

    // Navigation
    implementation(libs.hilt.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    // Room Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.core)

    testImplementation(libs.junit)
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.mockk)
    testImplementation(libs.turbine)
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")

    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.room.testing)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// JaCoCo coverage report task
tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")

    reports {
        xml.required.set(true)
        html.required.set(true)
    }

    val fileFilter = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        // DI/code-generation artifacts, not production logic
        "**/Hilt_*", "**/*_Factory*", "**/*_HiltModules*", "**/*_MembersInjector*",
        "**/di/**", "**/dagger/**", "**/hilt_aggregated_deps/**",
        "**/*_Impl*", "**/*_Database_Impl*",
        // JVM JaCoCo does not execute Android framework and Compose UI code.
        // Those sources are covered by connected Android tests separately.
        "**/ui/**",
        "**/MainActivity*",
        "**/VersahudApplication*",
        "**/data/bluetooth/**",
        "**/data/system/**",
        "**/data/local/AppDatabase*",
        "**/data/repository/DataStoreSettingsRepository*"
    )

    val classDirs = listOf(
        "${project.layout.buildDirectory.get()}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
        "${project.layout.buildDirectory.get()}/intermediates/javac/debug",
        "${project.layout.buildDirectory.get()}/tmp/kotlin-classes/debug"
    ).map { dir ->
        fileTree(dir) { setExcludes(fileFilter) }
    }

    classDirectories.setFrom(files(classDirs))
    sourceDirectories.setFrom(files(listOf("src/main/java", "src/main/kotlin")))
    executionData.setFrom(
        files("${project.layout.buildDirectory.get()}/jacoco/testDebugUnitTest.exec")
    )
}

tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    dependsOn("testDebugUnitTest")

    val fileFilter = listOf(
        "**/R.class", "**/R$*.class", "**/BuildConfig.*", "**/Manifest*.*",
        "**/Hilt_*", "**/*_Factory*", "**/*_HiltModules*", "**/*_MembersInjector*",
        "**/di/**", "**/dagger/**", "**/hilt_aggregated_deps/**",
        "**/*_Impl*", "**/*_Database_Impl*",
        "**/ui/**",
        "**/MainActivity*",
        "**/VersahudApplication*",
        "**/data/bluetooth/**",
        "**/data/system/**",
        "**/data/local/AppDatabase*",
        "**/data/repository/DataStoreSettingsRepository*"
    )

    val classDirs = listOf(
        "${project.layout.buildDirectory.get()}/intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes",
        "${project.layout.buildDirectory.get()}/intermediates/javac/debug",
        "${project.layout.buildDirectory.get()}/tmp/kotlin-classes/debug"
    ).map { dir ->
        fileTree(dir) { setExcludes(fileFilter) }
    }

    classDirectories.setFrom(files(classDirs))
    sourceDirectories.setFrom(files(listOf("src/main/java", "src/main/kotlin")))
    executionData.setFrom(
        files("${project.layout.buildDirectory.get()}/jacoco/testDebugUnitTest.exec")
    )
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "0.90".toBigDecimal()
            }
        }
    }
}
