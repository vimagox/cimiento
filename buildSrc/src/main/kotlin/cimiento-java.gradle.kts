// Every module of Cimiento's own: Java 8 bytecode whatever JDK builds it, no JavaFX.
plugins {
    `java-library`
}

val cimientoJava = (findProperty("cimiento.java") as String? ?: "8").toInt()

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(cimientoJava))
    }
}

repositories {
    mavenCentral()
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    "testImplementation"(catalog.findLibrary("junit4").get())
    "testImplementation"(catalog.findLibrary("hamcrest").get())
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-options", "-Werror"))
    if (cimientoJava >= 9) options.release.set(8) else {
        sourceCompatibility = "1.8"
        targetCompatibility = "1.8"
    }
}
