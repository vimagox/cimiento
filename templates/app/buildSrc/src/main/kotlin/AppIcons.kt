import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import javax.imageio.ImageIO
import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/**
 * Makes every icon the app needs from one square PNG (brand/icon.png, 1024 pixels is best): the window icons
 * (icons/app-<size>.png, resources) and the installers' (app.icns for macOS, app.ico for Windows, app.png for Linux).
 */
@CacheableTask
abstract class AppIcons : DefaultTask() {

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val source: RegularFileProperty

    /** Resources: icons/app-16.png to icons/app-256.png. */
    @get:OutputDirectory
    abstract val windowIcons: DirectoryProperty

    /** app.icns, app.ico and app.png. */
    @get:OutputDirectory
    abstract val installerIcons: DirectoryProperty

    @TaskAction
    fun make() {
        val image = ImageIO.read(source.get().asFile) ?: error("${source.get().asFile} is not a PNG")
        require(image.width == image.height) { "The app's icon must be square: ${source.get().asFile} is ${image.width}x${image.height}" }

        val icons = windowIcons.get().asFile.resolve("icons").apply { deleteRecursively(); mkdirs() }
        for (size in listOf(16, 32, 48, 64, 128, 256)) icons.resolve("app-$size.png").writeBytes(png(image, size))

        val out = installerIcons.get().asFile.apply { deleteRecursively(); mkdirs() }
        out.resolve("app.png").writeBytes(png(image, 512))
        out.resolve("app.ico").writeBytes(ico(image))
        out.resolve("app.icns").writeBytes(icns(image))
    }

    private fun png(image: BufferedImage, size: Int): ByteArray {
        val bytes = ByteArrayOutputStream()
        ImageIO.write(scaled(image, size), "png", bytes)
        return bytes.toByteArray()
    }

    /** Halves the image until it is near the size, then draws it at the size: smoother than one step. */
    private fun scaled(image: BufferedImage, size: Int): BufferedImage {
        var current = image
        while (current.width / 2 >= size) current = draw(current, current.width / 2)
        return if (current.width == size) current else draw(current, size)
    }

    private fun draw(image: BufferedImage, size: Int): BufferedImage {
        val out = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = out.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g.drawImage(image, 0, 0, size, size, null)
        g.dispose()
        return out
    }

    /** A Windows icon: PNG images, 16 to 256 pixels. */
    private fun ico(image: BufferedImage): ByteArray {
        val sizes = listOf(16, 24, 32, 48, 64, 128, 256)
        val images = sizes.map { png(image, it) }
        val bytes = ByteArrayOutputStream()
        val le = { v: Int, n: Int -> for (i in 0 until n) bytes.write((v shr (8 * i)) and 0xFF) }
        le(0, 2); le(1, 2); le(sizes.size, 2)
        var offset = 6 + 16 * sizes.size
        sizes.forEachIndexed { i, size ->
            bytes.write(if (size >= 256) 0 else size); bytes.write(if (size >= 256) 0 else size)
            bytes.write(0); bytes.write(0)
            le(1, 2); le(32, 2); le(images[i].size, 4); le(offset, 4)
            offset += images[i].size
        }
        images.forEach { bytes.write(it) }
        return bytes.toByteArray()
    }

    /** A macOS icon: PNG images, 16 to 1024 pixels, each under its type. */
    private fun icns(image: BufferedImage): ByteArray {
        val types = listOf("icp4" to 16, "icp5" to 32, "ic11" to 32, "ic12" to 64, "ic07" to 128, "ic13" to 256,
            "ic08" to 256, "ic14" to 512, "ic09" to 512, "ic10" to 1024)
        val body = ByteArrayOutputStream()
        DataOutputStream(body).use { out ->
            for ((type, size) in types) {
                val data = png(image, minOf(size, image.width))
                out.writeBytes(type); out.writeInt(8 + data.size); out.write(data)
            }
        }
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeBytes("icns"); out.writeInt(8 + body.size()); out.write(body.toByteArray())
        }
        return bytes.toByteArray()
    }
}

/** The file that holds the app's icon for this system's installers. */
fun File.installerIcon(os: String): File = resolve(
    when {
        os.contains("mac") -> "app.icns"
        os.contains("win") -> "app.ico"
        else -> "app.png"
    }
)
