plugins {
    id("com.android.application")
    jacoco
}

val appVersionName = "0.2.2"
val appVersionCode = 5

base {
    archivesName.set("tumbuh-v$appVersionName")
}

android {
    namespace = "com.vanipy.tumbuh"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.vanipy.tumbuh"
        minSdk = 26
        targetSdk = 34
        versionCode = appVersionCode
        versionName = appVersionName
    }

    signingConfigs {
        create("release") {
            val ks = System.getenv("TUMBUH_KEYSTORE_FILE")
            if (ks != null) {
                storeFile = file(ks)
                storePassword = System.getenv("TUMBUH_STORE_PASSWORD")
                keyAlias = System.getenv("TUMBUH_KEY_ALIAS")
                keyPassword = System.getenv("TUMBUH_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // JaCoCo measures only a covered run: without this AGP writes no exec file and the
            // coverage tasks are skipped, so the gate would verify nothing at all.
            enableUnitTestCoverage = true
        }
        release {
            if (System.getenv("TUMBUH_KEYSTORE_FILE") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all {
                it.systemProperty("robolectric.graphicsMode", "NATIVE")
                // Use Google's Maven Central mirror for runtime framework jars, and allow
                // offline tests to use a bundle generated from artifacts already resolved.
                it.systemProperty("robolectric.dependency.repo.id", "central-mirror")
                it.systemProperty(
                    "robolectric.dependency.repo.url",
                    "https://maven-central.storage-download.googleapis.com/maven2",
                )
                val bundle = project.findProperty("robolectricBundleDir") as String?
                if (bundle != null) {
                    it.systemProperty(
                        "robolectric.dependency.dir",
                        rootProject.file(bundle).absolutePath,
                    )
                }
            }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1") // test-only, not in the APK
    testImplementation("org.json:json:20240303")
}
jacoco { toolVersion = "0.8.16" }

// The measured classes are the ones the debug unit tests run against. Ask the task that writes
// them rather than guessing at AGP's intermediate layout.
// This app is Kotlin only, so the classes come from the Kotlin compile output. Generated classes
// (R, BuildConfig) are left out because the build writes them, not this repo.
val appClasses =
    fileTree(layout.buildDirectory.dir("intermediates/javac/debug/compileDebugJavaWithJavac/classes")) {
        include("com/vanipy/tumbuh/**")
        exclude("**/R.class", "**/R\$*.class", "**/BuildConfig.class")
    }

val coverageExec =
    layout.buildDirectory.file(
        "outputs/unit_test_code_coverage/debugUnitTest/testDebugUnitTest.exec"
    )

tasks.withType<Test>().configureEach {
    configure<JacocoTaskExtension> {
        // Robolectric needs the no-location classes measured, and the JDK's own generated
        // accessors must stay out of the agent or the test worker dies deserialising its config.
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

tasks.register<JacocoReport>("jacocoTestReport") {
    dependsOn("testDebugUnitTest")
    classDirectories.setFrom(appClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coverageExec)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(true)
    }
}

// The gate: every line and every branch of the app's own code, no exclusions and no ignore list.
// Defined before the suite reaches it, so the gap shows in a build rather than in a terminal.
tasks.register<JacocoCoverageVerification>("jacocoTestCoverageVerification") {
    // The report as well as the tests: the counters printed below come from the same report, and a
    // task that judges a figure nobody can look at is a task that passes by not being read.
    dependsOn("testDebugUnitTest", "jacocoTestReport")
    classDirectories.setFrom(appClasses)
    sourceDirectories.setFrom(files("src/main/java"))
    executionData.setFrom(coverageExec)
    violationRules {
        rule {
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = "1.0".toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = "1.0".toBigDecimal()
            }
        }
    }
    // Print the counters this task judged, not only the ratios it failed on: found, missed and the
    // ratio for each measure, so a number that disagrees with the report beside it is visible here
    // rather than argued about. The figures come from the same classes, sources and exec data the
    // limits above are checked against.
    //
    // doFirst, not doLast: a rule violation fails this task before any doLast runs, and the run
    // where the counters matter most is the red one - 24dc25a failed on "0.9" with nothing printed.
    doFirst {
        val csv = project.layout.buildDirectory
            .file("reports/jacoco/jacocoTestReport/jacocoTestReport.csv").get().asFile
        if (!csv.exists()) {
            logger.lifecycle("coverage counters: no report to read at $csv")
            return@doFirst
        }
        val lines = csv.readLines().filter { it.isNotBlank() }
        val header = lines.first().split(",")
        val rows = lines.drop(1)
        val out = StringBuilder("coverage counters the gate judged:")
        for (measure in listOf("INSTRUCTION", "BRANCH", "LINE", "METHOD")) {
            val missedAt = header.indexOf("${measure}_MISSED")
            val coveredAt = header.indexOf("${measure}_COVERED")
            if (missedAt < 0 || coveredAt < 0) continue
            var missed = 0L
            var covered = 0L
            for (row in rows) {
                val cells = row.split(",")
                missed += cells.getOrNull(missedAt)?.toLongOrNull() ?: 0L
                covered += cells.getOrNull(coveredAt)?.toLongOrNull() ?: 0L
            }
            val total = missed + covered
            val ratio = if (total == 0L) 100.0 else covered.toDouble() * 100.0 / total
            out.append(
                String.format("\n  %s: %d found, %d missed, %.2f%% covered", measure, total, missed, ratio)
            )
        }
        logger.lifecycle(out.toString())
    }
}
