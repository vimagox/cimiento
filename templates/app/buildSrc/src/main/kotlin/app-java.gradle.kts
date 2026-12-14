// Every module: the Java of -Pjdk (17 or later) and the OpenJFX that matches it; tests headless, with Monocle.
plugins {
    java
}

val jdk = (findProperty("jdk") as String? ?: "21").toInt()
require(jdk >= 17) { "The app needs Java 17 or later (-Pjdk=$jdk)." }
// OpenJFX N needs about JDK N-4: 21 runs on 17+, 25 on 23+
val openjfx = findProperty("openjfx") as String? ?: if (jdk >= 23) "25.0.5" else "21.0.13"
// the headless Monocle that matches that JavaFX (tests only)
val monocle = if (jdk >= 21) "21.0.2" else "17.0.10"
val platform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch").let { it == "aarch64" || it == "arm64" }
    when {
        os.contains("win") -> "win"
        os.contains("mac") -> if (arm) "mac-aarch64" else "mac"
        else -> if (arm) "linux-aarch64" else "linux"
    }
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(jdk)) }
}

repositories {
    mavenCentral()
}

val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

dependencies {
    for (m in listOf("base", "graphics", "controls")) "implementation"("org.openjfx:javafx-$m:$openjfx:$platform")
    "testImplementation"(libs.findLibrary("junit4").get())
    "testImplementation"(libs.findLibrary("hamcrest").get())
    "testImplementation"(libs.findLibrary("testfx-core").get())
    "testRuntimeOnly"("org.testfx:openjfx-monocle:$monocle")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-serial"))
}

tasks.withType<Test>().configureEach {
    systemProperty("java.awt.headless", "true")
    systemProperty("testfx.robot", "glass")
    systemProperty("testfx.headless", "true")
    systemProperty("prism.order", "sw")
    systemProperty("prism.text", "t2k")
    systemProperty("glass.platform", "Monocle")
    systemProperty("monocle.platform", "Headless")
    // JavaFX loads its native code: allowed, so Java 22+ does not warn
    if (jdk >= 22) jvmArgs("--enable-native-access=ALL-UNNAMED")
}

// A module that runs: JavaFX on the module path, as the installers' runtime has it, and the rest on the class path.
pluginManager.withPlugin("application") {
    // the project's source sets, read here: inside the task's block, the<...>() would look on the task
    val main = project.the<SourceSetContainer>()["main"]
    tasks.named<JavaExec>("run") {
        javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
        val all = main.runtimeClasspath
        classpath = all.filter { !it.name.startsWith("javafx-") }
        val javafx = all.filter { it.name.startsWith("javafx-") }
        jvmArgumentProviders.add(CommandLineArgumentProvider {
            listOf("--module-path", javafx.asPath, "--add-modules", "javafx.controls") +
                (if (jdk >= 22) listOf("--enable-native-access=javafx.graphics") else emptyList())
        })
    }
}
