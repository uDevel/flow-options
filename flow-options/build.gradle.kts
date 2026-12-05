plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.vanniktech.maven.publish)
}

android {
    namespace = "com.udevel.flow.options.lib"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        minSdk = 24
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}

val libraryVersion = providers.gradleProperty("VERSION_NAME").getOrElse("0.1.0-SNAPSHOT")
val shouldSignPublications = providers.gradleProperty("signingInMemoryKey").isPresent ||
    providers.gradleProperty("signing.keyId").isPresent ||
    providers.gradleProperty("mavenCentralUsername").isPresent

mavenPublishing {
    publishToMavenCentral()
    if (shouldSignPublications) {
        signAllPublications()
    }

    coordinates(
        groupId = "io.github.udevel",
        artifactId = "flow-options",
        version = libraryVersion,
    )

    pom {
        name.set("Flow Options")
        description.set(
            "A Jetpack Compose (Material 3) library for building sectioned preference and option screens where compact tiles wrap naturally in a flow layout and smoothly morph to full width when expanded.",
        )
        inceptionYear.set("2026")
        url.set("https://github.com/uDevel/flow-options")
        licenses {
            license {
                name.set("The Apache License, Version 2.0")
                url.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
                distribution.set("https://www.apache.org/licenses/LICENSE-2.0.txt")
            }
        }
        developers {
            developer {
                id.set("uDevel")
                name.set("Benny Chau")
                url.set("https://github.com/uDevel")
            }
        }
        scm {
            url.set("https://github.com/uDevel/flow-options")
            connection.set("scm:git:git://github.com/uDevel/flow-options.git")
            developerConnection.set("scm:git:ssh://git@github.com/uDevel/flow-options.git")
        }
    }
}
