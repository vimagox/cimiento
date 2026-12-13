package co.vimagox.cimiento;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/**
 * {@code cimiento package}: the app's installers for this system, by the app's own build ({@code ./gradlew
 * :app:package}). Run again, Gradle finds them up to date. Nothing is signed: docs/signing.md in the app says how.
 */
final class Package {

    private Package() {
    }

    /** The installers this system makes by default, as the app's build has them. */
    static List<String> defaultTypes(String os) {
        String o = os.toLowerCase(Locale.ROOT);
        if (o.contains("mac")) return Arrays.asList("dmg");
        if (o.contains("win")) return Arrays.asList("msi");
        return Arrays.asList("deb", "rpm");
    }

    /** The command that builds them, in the app's folder. */
    static List<String> command(Path dir, String os, String types) {
        List<String> command = new ArrayList<String>();
        if (os.toLowerCase(Locale.ROOT).contains("win")) {
            command.add("cmd");
            command.add("/c");
            command.add(dir.toAbsolutePath().normalize().resolve("gradlew.bat").toString());
        } else {
            command.add(dir.toAbsolutePath().normalize().resolve("gradlew").toString());
        }
        command.add(":app:package");
        if (types != null) command.add("-Pinstaller.types=" + types);
        return command;
    }

    /** {@code package [--dir <folder>] [--type <types>] [--dry-run] [--json]} */
    static int run(List<String> args, PrintStream out, PrintStream err) throws Args.UsageException, IOException {
        Args a = Args.parse(args, new HashSet<String>(Arrays.asList("--dry-run", "--json")),
                new HashSet<String>(Arrays.asList("--dir", "--type")));
        if (!a.words.isEmpty()) throw new Args.UsageException("package takes no words, only --dir, --type, --dry-run and --json");
        Path dir = Paths.get(a.option("--dir") == null ? "." : a.option("--dir"));
        if (!Doctor.isApp(dir)) throw new Args.UsageException(dir.toAbsolutePath().normalize() + " is not an app's folder");
        String os = System.getProperty("os.name", "");
        String typeOption = a.option("--type");
        List<String> types = typeOption == null ? defaultTypes(os) : Arrays.asList(typeOption.split("\\s*,\\s*"));
        boolean json = a.has("--json");
        List<String> command = command(dir, os, typeOption);

        // what would make an installer fail, before Gradle starts
        Doctor doctor = new Doctor(os, System.getenv());
        doctor.app(dir);
        List<String> problems = new ArrayList<String>();
        for (Doctor.Check c : doctor.checks()) {
            if (c.status.equals(Doctor.PROBLEM) && (c.area.equals("app") || c.area.equals("icon"))) problems.add(c.message);
        }
        if (!problems.isEmpty()) {
            if (json) {
                out.println(Json.write(Json.object("command", "package", "ok", false, "problems", problems)));
            } else {
                err.println("cimiento: the installers would fail; fix this first:");
                for (String p : problems) err.println("  " + p);
            }
            return Cimiento.PROBLEMS;
        }

        if (a.has("--dry-run")) {
            if (json) {
                out.println(Json.write(Json.object("command", "package", "ok", true, "dryRun", true,
                        "run", command, "types", types)));
            } else {
                out.println("would run  " + String.join(" ", command));
                out.println("would make  " + String.join(", ", types) + ", in app/build/installer");
            }
            return Cimiento.OK;
        }

        // Gradle's output goes where a person reads it; with --json, to stderr, so stdout is the result alone
        PrintStream log = json ? err : out;
        ProcessBuilder builder = new ProcessBuilder(command).directory(dir.toFile()).redirectErrorStream(true);
        int code;
        try {
            Process process = builder.start();
            process.getOutputStream().close();
            BufferedReader lines = new BufferedReader(new InputStreamReader(process.getInputStream(), Charset.defaultCharset()));
            String line;
            while ((line = lines.readLine()) != null) log.println(line);
            code = process.waitFor();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while the installers were built", e);
        }

        List<Object> installers = Json.list();
        List<String> found = new ArrayList<String>();
        for (String type : types) {
            Path folder = dir.resolve("app/build/installer").resolve(type);
            if (!Files.isDirectory(folder)) continue;
            try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*." + type)) {
                for (Path f : files) {
                    long size = Files.size(f);
                    installers.add(Json.object("type", type, "path", dir.relativize(f).toString().replace(File.separatorChar, '/'),
                            "bytes", size));
                    found.add(dir.relativize(f) + "  (" + (size + 524288) / 1048576 + " MB)");
                }
            }
        }
        boolean ok = code == 0;
        if (json) {
            out.println(Json.write(Json.object("command", "package", "ok", ok, "exitCode", code, "installers", installers)));
        } else if (ok) {
            out.println();
            out.println("Installers, not signed (docs/signing.md):");
            for (String f : found) out.println("  " + f);
        } else {
            err.println("cimiento: the app's build failed (exit code " + code + "): its output is above.");
        }
        return ok ? Cimiento.OK : Cimiento.PROBLEMS;
    }
}
