plugins { id("com.android.library"); id("org.jetbrains.kotlin.android") }
android { namespace = "ro.lumenvideostudio.core.datastore"; compileSdk = 36; defaultConfig { minSdk = 26 }
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget = "17" } }
dependencies { implementation("androidx.datastore:datastore-preferences:1.2.0") }
