plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }
android { namespace = "ro.lumenvideostudio.core.media"; compileSdk = 36; defaultConfig { minSdk = 26 }
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget = "17" } }
dependencies { implementation("androidx.media3:media3-common:1.9.0") }
