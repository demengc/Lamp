import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SonatypeHost

buildscript {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
    dependencies {
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.0.10")
    }
}

plugins {
    id("java")
    id("com.vanniktech.maven.publish") version "0.29.0" apply false
}

group = "dev.demeng.lamp"
version = "4.0.1-demeng.2"

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

subprojects {

    group = rootProject.group
    version = rootProject.version

    apply(plugin = "java")

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(8))
        }
    }

    if (path in setOf(":common", ":brigadier", ":bukkit")) {
        apply(plugin = "com.vanniktech.maven.publish")
        configure<MavenPublishBaseExtension> {
            coordinates(
                groupId = group as String,
                artifactId = "lamp.$name",
                version = version as String
            )
            pom {
                name.set("Lamp")
                description.set("A modern annotation-driven commands framework for Java")
                inceptionYear.set("2024")
                url.set("https://github.com/demengc/Lamp/")
                licenses {
                    license {
                        name.set("MIT")
                        url.set("https://mit-license.org/")
                        distribution.set("https://mit-license.org/")
                    }
                }
                developers {
                    developer {
                        id.set("revxrsal")
                        name.set("Revxrsal")
                        url.set("https://github.com/Revxrsal/")
                    }
                    developer {
                        id.set("demengc")
                        url.set("https://github.com/demengc/")
                    }
                }
                scm {
                    url.set("https://github.com/demengc/Lamp/")
                    connection.set("scm:git:https://github.com/demengc/Lamp.git")
                    developerConnection.set("scm:git:ssh://git@github.com/demengc/Lamp.git")
                }
            }

            publishToMavenCentral(SonatypeHost.CENTRAL_PORTAL)

            // Publishing locally doesn't need a key
            if (providers.gradleProperty("signingInMemoryKey").isPresent)
                signAllPublications()
        }
    }


    repositories {
        mavenCentral()
    }

    dependencies {
        compileOnly("org.projectlombok:lombok:1.18.30")
        annotationProcessor("org.projectlombok:lombok:1.18.30")

        compileOnly("org.jetbrains:annotations:26.1.0")
    }
}
