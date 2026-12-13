// The app's installers, for the system the build runs on: a runtime trimmed to the app's modules (jlink), and the
// installer around it and the app (jpackage). Both come from the JDK of -Pjdk. Nothing is signed: see docs/signing.md.
//
//   ./gradlew :app:package       the installers: .dmg on macOS, .msi on Windows, .deb and .rpm on Linux
//   ./gradlew :app:appImage      the app as it is installed, without an installer, in build/installer/image
import java.util.UUID

plugins {
    java
    application
}

val appName = property("app.name") as String
val appId = property("app.id") as String
val appVendor = property("app.vendor") as String
val appDescription = property("app.description") as String
val appModules = (property("app.modules") as String).split(",").map { it.trim() }.filter { it.isNotEmpty() }
val jdk = (findProperty("jdk") as String? ?: "21").toInt()
val os = System.getProperty("os.name").lowercase()

// jpackage takes one to three numbers; a -SNAPSHOT or other qualifier is left out
val installerVersion = project.version.toString().substringBefore('-')

val icons = tasks.register<AppIcons>("appIcons") {
    group = "build"
    description = "Makes the app's window and installer icons from brand/icon.png."
    source.set(rootProject.layout.projectDirectory.file("brand/icon.png"))
    windowIcons.set(layout.buildDirectory.dir("generated/icons/resources"))
    installerIcons.set(layout.buildDirectory.dir("generated/icons/installer"))
}
the<SourceSetContainer>()["main"].resources.srcDir(icons.flatMap { it.windowIcons })

val launcher = javaToolchains.launcherFor(java.toolchain)
val jdkHome = launcher.map { it.metadata.installationPath }
fun tool(name: String) = jdkHome.map { it.file("bin/" + name + if (os.contains("win")) ".exe" else "").asFile.path }

val runtimeJars = configurations.named("runtimeClasspath")
val javafxJars = runtimeJars.map { c -> c.filter { it.name.startsWith("javafx-") } }

// The languages of the app's words (messages_<tag>.properties), so the runtime keeps their dates and numbers.
val locales = provider {
    val tags = fileTree("src/main/resources") { include("**/messages_*.properties") }.files
        .map { it.name.removePrefix("messages_").removeSuffix(".properties").replace('_', '-') }
    (listOf("en") + tags).distinct().joinToString(",")
}

val runtimeDir = layout.buildDirectory.dir("installer/runtime")
val runtime = tasks.register<Exec>("appRuntime") {
    group = "distribution"
    description = "Links the Java runtime the installers carry: the app's modules (app.modules) and no more."
    inputs.files(javafxJars)
    inputs.property("modules", appModules)
    inputs.property("locales", locales)
    inputs.property("jdk", jdk)
    outputs.dir(runtimeDir)
    doFirst {
        delete(runtimeDir)
        executable(tool("jlink").get())
    }
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(
            "--module-path", javafxJars.get().asPath,
            "--add-modules", (appModules + "jdk.localedata").joinToString(","),
            "--include-locales", locales.get(),
            "--strip-debug", "--no-header-files", "--no-man-pages",
            "--compress", if (jdk >= 21) "zip-6" else "2",
            "--output", runtimeDir.get().asFile.path,
        )
    })
    // JavaFX's native libraries beside the JDK's, where it looks first: else it unpacks them into the person's home
    // folder each time its version changes, as unsigned files
    doLast {
        copy {
            javafxJars.get().forEach { from(zipTree(it)) { include("*.dll", "*.dylib", "*.so") } }
            into(runtimeDir.map { it.dir(if (os.contains("win")) "bin" else "lib") })
        }
    }
}

// The app's jar and the jars it needs, but JavaFX's: those are modules in the runtime.
val inputDir = layout.buildDirectory.dir("installer/input")
val input = tasks.register<Sync>("installerInput") {
    from(tasks.named("jar"))
    from(runtimeJars.map { c -> c.filter { !it.name.startsWith("javafx-") } })
    into(inputDir)
}

fun jpackage(type: String, dest: Provider<Directory>) = listOf(
    "--type", type,
    "--name", appName,
    "--app-version", installerVersion,
    "--vendor", appVendor,
    "--description", appDescription,
    "--input", inputDir.get().asFile.path,
    "--main-jar", tasks.named<Jar>("jar").get().archiveFileName.get(),
    "--main-class", the<JavaApplication>().mainClass.get(),
    "--runtime-image", runtimeDir.get().asFile.path,
    "--icon", icons.get().installerIcons.get().asFile.installerIcon(os).path,
    "--dest", dest.get().asFile.path,
) + (if (jdk >= 22) listOf("--java-options", "--enable-native-access=javafx.graphics") else emptyList()) + when {
    type == "app-image" -> emptyList()
    os.contains("mac") -> listOf("--mac-package-identifier", appId)
    // the same id for every version of the app, so a new one replaces the old
    os.contains("win") -> listOf("--win-menu", "--win-shortcut", "--win-dir-chooser",
        "--win-upgrade-uuid", UUID.nameUUIDFromBytes(appId.toByteArray()).toString())
    else -> listOf("--linux-package-name", appName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-'),
        "--linux-shortcut", "--linux-menu-group", "Utility")
}

fun Exec.packaging(type: String, dest: Provider<Directory>) {
    dependsOn(runtime, input, icons)
    inputs.dir(runtimeDir)
    inputs.dir(inputDir)
    inputs.files(icons)
    outputs.dir(dest)
    doFirst {
        delete(dest)
        executable(tool("jpackage").get())
    }
    argumentProviders.add(CommandLineArgumentProvider { jpackage(type, dest) })
}

tasks.register<Exec>("appImage") {
    group = "distribution"
    description = "Makes the app as it is installed, without an installer, in build/installer/image."
    packaging("app-image", layout.buildDirectory.dir("installer/image"))
}

// The system's own installers; -Pinstaller.types=deb (for example) for others it can build.
val types = (findProperty("installer.types") as String?)?.split(",")?.map { it.trim() } ?: when {
    os.contains("mac") -> listOf("dmg")
    os.contains("win") -> listOf("msi")
    else -> listOf("deb", "rpm")
}
val installers = types.map { type ->
    tasks.register<Exec>("installer" + type.replaceFirstChar { it.uppercase() }) {
        group = "distribution"
        description = "Makes the app's .$type installer in build/installer/$type."
        packaging(type, layout.buildDirectory.dir("installer/$type"))
    }
}

tasks.register("package") {
    group = "distribution"
    description = "Makes the app's installers for this system: ${types.joinToString(", ") { ".$it" }}."
    dependsOn(installers)
}
