plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.notes"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.notes2"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// Библиотеки. SQLite встроен в Android, отдельная зависимость для него не нужна.
dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")         // AppCompatActivity, Toolbar, SearchView
    implementation("androidx.activity:activity:1.10.1")          // EdgeToEdge, OnBackPressedCallback
    implementation("androidx.fragment:fragment:1.8.5")           // Fragment, FragmentManager
    implementation("androidx.recyclerview:recyclerview:1.4.0")   // RecyclerView, ItemTouchHelper, DiffUtil
    implementation("com.google.android.material:material:1.12.0") // карточки, FAB, чипы, диалоги

    testImplementation("junit:junit:4.13.2")
}
