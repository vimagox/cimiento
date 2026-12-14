import java.net.HttpURLConnection
import java.net.URI
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// ----- Releasing (RELEASING.md) -----
//
// ./gradlew stageRelease -Pversion=0.1.0 stages the command line for Maven Central (gradle/central.gradle.kts), checks and
// bundles it in build/central, and puts the command line's zip with its checksums in build/release, for the GitHub
// release. It uploads nothing. publishToCentral uploads the bundle; a person runs it, with their token and key.

val centralDir = layout.buildDirectory.dir("central")
val releaseDir = layout.buildDirectory.dir("release")
val releaseVersion = providers.gradleProperty("version").getOrElse("unspecified")

/** Bundles this version's staged files; returns the bundle and what Central would refuse in it. */
fun bundleStaged(root: File, version: String): Pair<File, List<String>> {
    val repo = root.resolve("repository")
    val bundle = root.resolve("cimiento-$version-central.zip")
    // this version's files only: earlier versions staged in the same folder stay out
    val files = repo.walkTopDown().filter { it.isFile && it.parentFile.name == version && !it.name.startsWith("maven-metadata") }.toList()
    if (files.isEmpty()) throw GradleException("Nothing staged for version $version in $repo")
    val problems = mutableListOf<String>()
    for (f in files.filter { it.extension in listOf("jar", "pom", "module") }) {
        for (sum in listOf("md5", "sha1")) if (!File(f.path + "." + sum).exists()) problems.add("${f.name}: no .$sum")
        if (!File(f.path + ".asc").exists()) problems.add("${f.name}: not signed")
    }
    for (pom in files.filter { it.extension == "pom" }) {
        val base = pom.path.removeSuffix(".pom")
        for (kind in listOf("sources", "javadoc")) if (!File("$base-$kind.jar").exists()) problems.add("${pom.name}: no $kind jar")
    }
    if (version.endsWith("SNAPSHOT") || version == "unspecified") problems.add("version $version: Central takes releases only")
    bundle.parentFile.mkdirs()
    ZipOutputStream(bundle.outputStream()).use { zip ->
        for (f in files) {
            zip.putNextEntry(ZipEntry(f.relativeTo(repo).invariantSeparatorsPath))
            f.inputStream().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
    return bundle to problems
}

val stageForCentral = tasks.register("stageForCentral") {
    group = "publishing"
    description = "Stages co.vimagox.cimiento:cimiento for Maven Central in build/central and bundles it; uploads nothing."
    dependsOn(":cimiento:publishAllPublicationsToStagingRepository")
    val root = centralDir.map { it.asFile }
    val version = releaseVersion
    doLast {
        val (bundle, problems) = bundleStaged(root.get(), version)
        logger.lifecycle("Staged co.vimagox.cimiento:cimiento:$version in $bundle")
        if (problems.isEmpty()) logger.lifecycle("The bundle is complete: signed, with checksums, sources and javadoc.")
        else logger.lifecycle("Not ready for Central yet:\n  " + problems.joinToString("\n  "))
    }
}

tasks.register("stageRelease") {
    group = "publishing"
    description = "Stages the Central bundle (stageForCentral) and the command line's zip with SHA256SUMS in build/release."
    dependsOn(stageForCentral, ":cimiento:distZip")
    val out = releaseDir
    val version = releaseVersion
    val zips = project(":cimiento").layout.buildDirectory.dir("distributions")
    doLast {
        val dir = out.get().asFile.apply { deleteRecursively(); mkdirs() }
        val zip = zips.get().file("cimiento-$version.zip").asFile
        if (!zip.isFile) throw GradleException("No $zip: the command line's zip was not built for version $version")
        val copied = zip.copyTo(dir.resolve(zip.name))
        val sum = MessageDigest.getInstance("SHA-256").digest(copied.readBytes()).joinToString("") { "%02x".format(it) }
        dir.resolve("SHA256SUMS").writeText("$sum  ${copied.name}\n")
        logger.lifecycle("The command line for the GitHub release: $copied (and SHA256SUMS beside it)")
    }
}

tasks.register("publishToCentral") {
    group = "publishing"
    description = "Stages co.vimagox.cimiento:cimiento and uploads the bundle to the Central Portal (-Pversion=x.y.z, token and key given)."
    dependsOn(stageForCentral)
    val version = releaseVersion
    val root = centralDir.map { it.asFile }
    val user = providers.gradleProperty("centralUsername").orElse(providers.environmentVariable("CENTRAL_USERNAME"))
    val password = providers.gradleProperty("centralPassword").orElse(providers.environmentVariable("CENTRAL_PASSWORD"))
    val publishing = providers.gradleProperty("central.publish").getOrElse("user_managed").uppercase()
    doLast {
        val (bundle, problems) = bundleStaged(root.get(), version)
        if (problems.isNotEmpty()) throw GradleException("The bundle is not ready for Central:\n  " + problems.joinToString("\n  "))
        if (!user.isPresent || !password.isPresent) {
            throw GradleException("Give the Central Portal user token: centralUsername and centralPassword (Gradle properties or ORG_GRADLE_PROJECT_...)")
        }
        if (publishing !in listOf("USER_MANAGED", "AUTOMATIC")) throw GradleException("-Pcentral.publish is user_managed or automatic")
        val boundary = "----cimiento" + System.nanoTime()
        val url = URI("https://central.sonatype.com/api/v1/publisher/upload?name=cimiento-$version&publishingType=$publishing").toURL()
        val c = url.openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.doOutput = true
        val token = Base64.getEncoder().encodeToString("${user.get()}:${password.get()}".toByteArray())
        c.setRequestProperty("Authorization", "Bearer $token")
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        c.outputStream.use { out ->
            out.write("--$boundary\r\nContent-Disposition: form-data; name=\"bundle\"; filename=\"${bundle.name}\"\r\nContent-Type: application/octet-stream\r\n\r\n".toByteArray())
            bundle.inputStream().use { it.copyTo(out) }
            out.write("\r\n--$boundary--\r\n".toByteArray())
        }
        val code = c.responseCode
        val answer = (if (code in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.readText() ?: ""
        if (code !in 200..299) throw GradleException("The Central Portal refused the bundle ($code): $answer")
        logger.lifecycle("Uploaded ${bundle.name}: deployment $answer. " + if (publishing == "USER_MANAGED")
            "Look at it on https://central.sonatype.com/publishing/deployments and press Publish." else "It publishes once validated.")
    }
}
