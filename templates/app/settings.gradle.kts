plugins {
    // Downloads the JDK of -Pjdk when no installed one matches.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "my-app"

include("components", "app")
