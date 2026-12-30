// The site, vimagox.dev/cimiento: ./gradlew :cimiento-site:site writes it to cimiento-site/build/site.
plugins {
    id("cimiento-java")
}

description = "Cimiento's site: the landing page and the pages site/docs.txt lists."

dependencies {
    implementation(libs.commonmark)
    implementation(libs.commonmark.tables)
    implementation(libs.commonmark.anchors)
}

tasks.register<JavaExec>("site") {
    group = "cimiento"
    description = "Writes the site to build/site."
    classpath = sourceSets.main.get().runtimeClasspath
    mainClass.set("co.vimagox.cimiento.site.SiteBuilder")
    val root = rootProject.layout.projectDirectory
    val out = layout.buildDirectory.dir("site")
    inputs.dir(root.dir("site"))
    inputs.dir(root.dir("brand"))
    // the pages docs.txt lists, wherever in the repository they are
    inputs.files(provider {
        root.file("site/docs.txt").asFile.readLines().map { it.trim() }.filter { it.endsWith(".md") }.map { root.file(it) }
    })
    outputs.dir(out)
    argumentProviders.add(CommandLineArgumentProvider {
        listOf(root.asFile.path, out.get().asFile.path)
    })
}
