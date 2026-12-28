plugins { id("com.android.application") version "8.10.1"; id("org.jetbrains.kotlin.android") version "2.0.21" }
android { namespace="uk.co.oddbear.doodle"; compileSdk=36; defaultConfig { applicationId="uk.co.oddbear.doodle"; minSdk=23; targetSdk=36; versionCode=2; versionName="1.0" } }
dependencies { implementation("androidx.core:core:1.13.1"); testImplementation("junit:junit:4.13.2") }
android { compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
kotlin { jvmToolchain(17) }
