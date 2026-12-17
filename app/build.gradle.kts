plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21" }
android { namespace="uk.co.oddbear.doodle"; compileSdk=35; defaultConfig { applicationId="uk.co.oddbear.doodle"; minSdk=23; targetSdk=34; versionCode=1; versionName="0.1" } }
dependencies { implementation("androidx.core:core:1.13.1"); testImplementation("junit:junit:4.13.2") }
android { compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 } }
kotlin { jvmToolchain(17) }
