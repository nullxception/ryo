/*
 *
 *   Copyright 2023 Einstein Blanco
 *   Copyright 2026 Chaldealabs
 *
 *   Licensed under the GNU General Public License v3.0 (the "License");
 *   you may not use this file except in compliance with the License.
 *   You may obtain a copy of the License at
 *
 *       https://www.gnu.org/licenses/gpl-3.0
 *
 *   Unless required by applicable law or agreed to in writing, software
 *   distributed under the License is distributed on an "AS IS" BASIS,
 *   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *   See the License for the specific language governing permissions and
 *   limitations under the License.
 *
 */

import java.util.Properties
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose)
    alias(libs.plugins.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.ktrs.ktlint)
    alias(libs.plugins.room)
}

ktlint {
    version.set("1.8.0")
    kotlinScriptAdditionalPaths {
        include(
            rootProject.fileTree(rootProject.projectDir) {
                include("*.kts")
            },
        )
    }
}

android {
    namespace = "com.android.geto"
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "id.chaldea.ryo"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        vectorDrawables.useSupportLibrary = true
    }
    val keyPropsFile = rootProject.file("key.properties")
    if (keyPropsFile.exists()) {
        signingConfigs {
            create("key") {
                val keyPropsFile = rootProject.file("key.properties")
                Properties()
                    .apply {
                        keyPropsFile.inputStream().use(::load)
                    }
                    .takeIf { it["storeFile"] != null }
                    ?.let {
                        keyAlias = it["keyAlias"].toString()
                        keyPassword = it["keyPassword"].toString()
                        storeFile = rootProject.file(it["storeFile"].toString())
                        storePassword = it["storePassword"].toString()
                    }
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            if (keyPropsFile.exists()) signingConfig = signingConfigs.getByName("key")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keyPropsFile.exists()) signingConfig = signingConfigs.getByName("key")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures.compose = true

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        resources.excludes += "/META-INF/**/LICENSE.txt"
        resources.excludes += "/DebugProbesKt.bin"
    }

    androidResources {
        localeFilters += "en"
    }
}

kotlin.compilerOptions {
    jvmTarget.set(JvmTarget.JVM_11)
}

extensions.configure<ComposeCompilerGradlePluginExtension> {
    stabilityConfigurationFiles.add(rootProject.layout.projectDirectory.file("compose_compiler_config.conf"))

    val projectBuildDirectory = rootProject.layout.buildDirectory.dir(projectDir.toRelativeString(rootDir))
    if (providers.gradleProperty("enableComposeCompilerMetrics").orNull?.toBoolean() == true) {
        metricsDestination.set(projectBuildDirectory.map { it.dir("compose-metrics") })
    }
    if (providers.gradleProperty("enableComposeCompilerReports").orNull?.toBoolean() == true) {
        reportsDestination.set(projectBuildDirectory.map { it.dir("compose-reports") })
    }
}

ksp {
    arg("room.generateKotlin", "true")
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.accompanist.permissions)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.iconsExtended)
    implementation(libs.haze)
    implementation(libs.haze.blur)
    implementation(libs.haze.glass)
    implementation(libs.androidx.compose.runtime)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.hilt.android)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)

    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    ksp(libs.room.compiler)

    debugImplementation(libs.androidx.compose.ui.tooling)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
}
