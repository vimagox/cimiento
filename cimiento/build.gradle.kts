// The command line: `cimiento <command>`. Java 8 bytecode, no dependency.
plugins {
    id("cimiento-java")
    application
}

apply(from = rootProject.file("gradle/central.gradle.kts"))

description = "Cimiento: makes JavaFX apps that start with Abanico, Ladrillo and Huella wired together."

application {
    mainClass.set("co.vimagox.cimiento.Cimiento")
}

// The template, inside the jar as resources, with index.txt listing its files: `new app` copies it from there.
val templateFiles = rootProject.layout.projectDirectory.dir("templates/app")
val templateResources = layout.buildDirectory.dir("generated/template")
// Plain file code rather than a Copy, and a name that starts with a dot stored with _ before it (Template.java): Gradle's
// default excludes leave .gitignore and .gitattributes out of every copy, processResources' included.
val skipped = setOf("build", ".gradle", ".kotlin", ".idea", ".DS_Store")
val template = tasks.register("template") {
    description = "Puts templates/app/ into the command line's resources, with the list of its files."
    val from = templateFiles.asFile
    val into = templateResources.map { it.dir("co/vimagox/cimiento/template/app").asFile }
    inputs.files(fileTree(from) { exclude("**/build/**", "**/.gradle/**") }).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(from.resolve(".gitignore"), from.resolve(".gitattributes")).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(templateResources)
    doLast {
        val root = into.get().apply { deleteRecursively(); mkdirs() }
        val files = from.walkTopDown()
            .onEnter { it == from || it.name !in skipped }
            .filter { it.isFile && it.name !in skipped && !it.name.endsWith(".iml") }
            .toList()
        val stored = { path: String -> path.split('/').joinToString("/") { if (it.startsWith(".")) "_$it" else it } }
        for (file in files) file.copyTo(root.resolve(stored(file.relativeTo(from).invariantSeparatorsPath)))
        val paths = files.map { it.relativeTo(from).invariantSeparatorsPath }.sorted()
        root.resolve("index.txt").writeText(paths.joinToString("\n", postfix = "\n"))
    }
}
sourceSets["main"].resources.srcDir(files(templateResources).builtBy(template))

tasks.jar {
    manifest {
        attributes(
            "Main-Class" to application.mainClass.get(),
            "Implementation-Title" to "Cimiento",
            "Implementation-Version" to project.version,
        )
    }
}

tasks.named<JavaExec>("run") {
    javaLauncher.set(javaToolchains.launcherFor(java.toolchain))
    workingDir = rootProject.projectDir
}
