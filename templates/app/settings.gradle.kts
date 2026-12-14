pluginManagement {
    repositories {
        mavenCentral()          // Abanico's plugin (co.vimagox.abanico) is on Maven Central, not the Plugin Portal
        gradlePluginPortal()
    }
}

plugins {
    // Downloads the JDK of -Pjdk when no installed one matches.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "my-app"

include("components", "app", "workbench")
