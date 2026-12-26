plugins {
    id("com.android.application") version "9.1.1"
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21"
}

android {
    namespace = "org.milk13.joint.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "org.milk13.joint.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = project.version.toString()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += setOf(
                "META-INF/INDEX.LIST",
                "META-INF/io.netty.versions.properties",
                "META-INF/LICENSE*",
                "META-INF/NOTICE*",
                "META-INF/*.kotlin_module",
            )
        }
    }

    sourceSets {
        getByName("androidTest") {
            assets.directories.add(layout.projectDirectory.dir("../protocol/src/test/resources/golden").asFile.path)
        }
    }
}

dependencies {
    implementation(project(":client-core"))
    implementation(project(":client-texts"))
    implementation(project(":client-okhttp"))

    implementation(libs.android.core.ktx)
    implementation(libs.android.lifecycle.runtime.ktx)
    implementation(libs.android.activity.compose)
    implementation(platform(libs.android.compose.bom))
    implementation(libs.android.compose.ui)
    implementation(libs.android.compose.ui.graphics)
    implementation(libs.android.compose.ui.tooling.preview)
    implementation(libs.android.compose.material3)

    testImplementation(libs.android.junit4)

    androidTestImplementation(libs.android.test.junit)
    androidTestImplementation(libs.android.espresso.core)
    androidTestImplementation(platform(libs.android.compose.bom))
    androidTestImplementation(libs.android.compose.ui.test.junit4)

    debugImplementation(libs.android.compose.ui.tooling)
    debugImplementation(libs.android.compose.ui.test.manifest)
}
