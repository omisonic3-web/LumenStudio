plugins { id("com.android.library"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.kapt") }
android { namespace = "ro.lumenvideostudio.core.database"; compileSdk = 36; defaultConfig { minSdk = 26 }
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }; kotlinOptions { jvmTarget = "17" } }
dependencies {
    api("androidx.room:room-runtime:2.8.3")
    api("androidx.room:room-ktx:2.8.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    kapt("androidx.room:room-compiler:2.8.3")
}
