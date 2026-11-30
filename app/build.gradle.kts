plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.ksp)
}

android {
  namespace = "pl.ninozaur.lists"
  compileSdk = 37
  defaultConfig {
    applicationId = "pl.ninozaur.lists"
    minSdk = 26
    targetSdk = 37
    versionCode = 1
    versionName = "1.0"
    // A separate copy for testing first start without touching the installed app: -PidSuffix=.test
    (project.findProperty("idSuffix") as String?)?.let { applicationIdSuffix = it }
  }
  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }
  buildFeatures {
    compose = true
    buildConfig = false
  }
  androidResources { generateLocaleConfig = true }
}

kotlin {
  jvmToolchain(21)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.compose.icons.extended)
  implementation(libs.play.services.location)
  implementation(libs.kotlinx.coroutines.play.services)
  debugImplementation(libs.androidx.compose.ui.tooling)

  implementation(libs.room.runtime)
  implementation(libs.room.ktx)
  ksp(libs.room.compiler)

  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
}

// Unit tests read the dictionary and logos from the assets folder: rerun them when it changes.
tasks.withType<Test>().configureEach {
  inputs.dir("src/main/assets").withPropertyName("assets").withPathSensitivity(PathSensitivity.RELATIVE)
}
