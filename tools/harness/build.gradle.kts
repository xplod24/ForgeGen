plugins { kotlin("jvm") version "2.4.10" }

kotlin { jvmToolchain(21) }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("com.squareup.okhttp3:okhttp:5.4.0")
    implementation("com.squareup.okhttp3:logging-interceptor:5.4.0")
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation("com.google.code.gson:gson:2.14.0")
    implementation("org.json:json:20240303")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.4.0")
    testImplementation("io.mockk:mockk:1.14.11")
    testImplementation("junit:junit:4.13.2")
}

// The app's own code of this checkout, copied into the build at every run: a new file in the app's package or in
// gallery/ is here by itself. Compose screens, activities and services the stubs cannot load stay out; the emulator
// tests and the screenshot rig cover them.
val appSources by tasks.registering(Sync::class) {
    from("../../app/src/main/java/com/example/forgegen") {
        include("*.kt", "gallery/*.kt", "ui/components/PromptTags.kt")
        exclude(
            "AppLicense.kt",
            "AppLock.kt",
            "ForgeApp.kt",
            "ForgeTheme.kt",
            "MainActivity.kt",
            "MainScreen.kt",
            "QueueTileService.kt",
            "WidgetViews.kt",
        )
    }
    into(layout.buildDirectory.dir("app-sources/main"))
}

// The app's unit tests that also say something about the code running against the stubs.
val appTests by tasks.registering(Sync::class) {
    from("../../app/src/test/java/com/example/forgegen") {
        include(
            "DebugModeTest.kt",
            "ForgeQueueManagerAdvancedTest.kt",
            "ForgeQueueManagerTest.kt",
            "ForgeSettingsManagerConfigTest.kt",
            "ForgeUpdateManagerTest.kt",
            "GalleryFoldersTest.kt",
            "GalleryOutputFolderTest.kt",
            "InfotextTest.kt",
            "MarkdownTest.kt",
            "MetadataStripperTest.kt",
            "PngMetadataTest.kt",
            "QueueEstimateTest.kt",
            "SelfUpdateTest.kt",
            "Txt2ImgImagesTest.kt",
            "ui/components/PromptTagsTest.kt",
        )
    }
    into(layout.buildDirectory.dir("app-sources/test"))
}

sourceSets {
    main { kotlin.srcDir(appSources) }
    test { kotlin.srcDir(appTests) }
}

tasks.test {
    // Managers are process-wide singletons (objects): give every test class a fresh JVM.
    forkEvery = 1
    // Four classes at a time (3.13.0): most of their time is waiting (retries, pings), not computing, so the timing
    // holds. 12 minutes became 4 on four cores; "-Pforks=1" runs them one by one.
    maxParallelForks = (findProperty("forks") as String?)?.toInt() ?: Runtime.getRuntime().availableProcessors().coerceIn(1, 4)
    testLogging {
        events("passed", "failed", "skipped")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
