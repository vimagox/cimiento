// The command line: `cimiento <command>`. Java 8 bytecode, no dependency.
plugins {
    id("cimiento-java")
    application
}

description = "Cimiento: makes JavaFX apps that start with Abanico, Ladrillo and Huella wired together."

application {
    mainClass.set("co.vimagox.cimiento.Cimiento")
}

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
}
