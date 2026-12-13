package co.vimagox.cimiento;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.imageio.ImageIO;

/**
 * {@code cimiento doctor}: what is missing or out of date, in the Java and tools here and, in an app's folder, in the
 * app. It only reads: run again, it says the same.
 */
final class Doctor {

    static final String OK = "ok";
    static final String WARNING = "warning";
    static final String PROBLEM = "problem";

    /** One finding: its area (java, tools, app, icon, translations), how bad it is, and what it says. */
    static final class Check {
        final String area;
        final String status;
        final String message;

        Check(String area, String status, String message) {
            this.area = area;
            this.status = status;
            this.message = message;
        }
    }

    private final List<Check> checks = new ArrayList<Check>();
    private final String os;
    private final Map<String, String> env;

    Doctor(String os, Map<String, String> env) {
        this.os = os.toLowerCase(Locale.ROOT);
        this.env = env;
    }

    private void add(String area, String status, String message) {
        checks.add(new Check(area, status, message));
    }

    List<Check> checks() {
        return checks;
    }

    /** The Java Gradle runs on (JAVA_HOME), and what the installers need from it and from the system. */
    void environment() {
        String home = env.get("JAVA_HOME");
        if (home == null || home.isEmpty()) {
            add("java", WARNING, "JAVA_HOME is not set: Gradle runs on the java on the PATH, which must be 17 or later");
        } else {
            Path release = Paths.get(home, "release");
            int feature = feature(release);
            if (feature == 0) add("java", PROBLEM, "JAVA_HOME (" + home + ") is not a JDK: no release file");
            else if (feature < 17) add("java", PROBLEM, "JAVA_HOME is Java " + feature + "; Gradle needs 17 or later");
            else add("java", OK, "JAVA_HOME is Java " + feature + " (" + home + ")");
            if (feature >= 17 && !Files.isRegularFile(Paths.get(home, "bin", exe("jpackage")))) {
                add("java", WARNING, "JAVA_HOME has no jpackage: the installers need a full JDK");
            }
        }
        if (os.contains("win")) {
            if (onPath("candle.exe") && onPath("light.exe") || wix3Installed()) add("tools", OK, "WiX 3, for the .msi");
            else add("tools", WARNING, "WiX 3 is not installed: the .msi needs it (https://wixtoolset.org)");
        } else if (!os.contains("mac")) {
            if (onPath("dpkg-deb") && onPath("fakeroot")) add("tools", OK, "dpkg-deb and fakeroot, for the .deb");
            else add("tools", WARNING, "dpkg-deb or fakeroot is missing: the .deb needs them");
            if (onPath("rpmbuild")) add("tools", OK, "rpmbuild, for the .rpm");
            else add("tools", WARNING, "rpmbuild is missing: the .rpm needs it (the rpm package)");
        }
    }

    /** Whether {@code dir} is an app made from the template: it has gradle.properties with app.name. */
    static boolean isApp(Path dir) {
        Properties p = properties(dir.resolve("gradle.properties"));
        return p != null && p.getProperty("app.name") != null;
    }

    /** The app in {@code dir}: its names, version and Java, its icon and its translations. */
    void app(Path dir) {
        Properties p = properties(dir.resolve("gradle.properties"));
        if (p == null) return;
        String name = p.getProperty("app.name", "");
        String id = p.getProperty("app.id", "");
        String vendor = p.getProperty("app.vendor", "");
        if (name.equals(Template.NAME)) add("app", WARNING, "app.name is still the template's, " + Template.NAME);
        if (id.equals(Template.PACKAGE) || id.startsWith("com.example.")) {
            add("app", WARNING, "app.id is " + id + ": a domain of your own, reversed, names the app on every system");
        }
        if (vendor.equals(Template.VENDOR) || vendor.isEmpty()) add("app", WARNING, "app.vendor is not yours yet: " + vendor);

        String version = p.getProperty("version", "");
        if (!version.matches("[1-9][0-9]*(\\.[0-9]+){0,2}(-.*)?")) {
            add("app", PROBLEM, "version " + version + " is not one an installer takes: one to three numbers, the first not 0");
        }
        String jdk = p.getProperty("jdk", "");
        try {
            if (Integer.parseInt(jdk) < 17) add("app", PROBLEM, "jdk=" + jdk + ": the app needs Java 17 or later");
        } catch (NumberFormatException e) {
            add("app", PROBLEM, "jdk is not a Java version: " + jdk);
        }
        if (checksOf("app").isEmpty()) add("app", OK, name + " (" + id + ") " + version + ", on Java " + jdk);

        icon(dir.resolve("brand").resolve("icon.png"));
        translations(dir);
    }

    private void icon(Path file) {
        if (!Files.isRegularFile(file)) {
            add("icon", PROBLEM, "brand/icon.png is missing: every icon of the app is made from it");
            return;
        }
        BufferedImage image;
        try {
            image = ImageIO.read(file.toFile());
        } catch (IOException e) {
            image = null;
        }
        if (image == null) add("icon", PROBLEM, "brand/icon.png is not a PNG");
        else if (image.getWidth() != image.getHeight()) {
            add("icon", PROBLEM, "brand/icon.png is " + image.getWidth() + "x" + image.getHeight() + "; it must be square");
        } else if (image.getWidth() < 1024) {
            add("icon", WARNING, "brand/icon.png is " + image.getWidth() + " pixels; 1024 keeps it sharp on every system");
        } else {
            add("icon", OK, "brand/icon.png, " + image.getWidth() + " pixels");
        }
    }

    /** Every language's words: each has every key of the English ones, and Messages.LANGUAGES lists them all. */
    private void translations(Path dir) {
        Path base = find(dir.resolve("app").resolve("src").resolve("main").resolve("resources"), "messages.properties");
        if (base == null) {
            add("translations", WARNING, "no messages.properties in app/src/main/resources");
            return;
        }
        Properties english = properties(base);
        Set<String> tags = new TreeSet<String>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(base.getParent(), "messages_*.properties")) {
            List<Path> files = new ArrayList<Path>();
            for (Path file : stream) files.add(file);
            Collections.sort(files);
            for (Path file : files) {
                String tag = file.getFileName().toString().replaceAll("^messages_|\\.properties$", "").replace('_', '-');
                tags.add(tag);
                Properties words = properties(file);
                List<String> missing = new ArrayList<String>();
                for (String key : new TreeSet<String>(english.stringPropertyNames())) {
                    String text = words.getProperty(key);
                    if (text == null || text.trim().isEmpty()) missing.add(key);
                }
                if (!missing.isEmpty()) {
                    add("translations", PROBLEM, tag + ": " + missing.size() + " keys missing: " + String.join(", ", missing));
                } else if (untranslated(file) > 0) {
                    add("translations", WARNING, tag + ": " + untranslated(file) + " keys still marked \""
                            + AddLanguage.TO_TRANSLATE + "\"");
                } else {
                    add("translations", OK, tag + ": every key (" + english.size() + ")");
                }
            }
        } catch (IOException e) {
            add("translations", PROBLEM, "the translations could not be read: " + e.getMessage());
            return;
        }
        Set<String> listed = listedLanguages(base.getParent(), dir);
        if (listed != null) {
            Set<String> withFiles = new TreeSet<String>(tags);
            withFiles.add("en");
            if (!listed.equals(withFiles)) {
                add("translations", PROBLEM, "Messages.LANGUAGES lists " + listed + " but the bundles are for " + withFiles);
            }
        }
    }

    /** Messages.java, in the source package that holds the bundles; null when there is none. */
    static Path messagesJava(Path dir, Path resources) {
        Path relative = dir.resolve("app/src/main/resources").relativize(resources);
        Path messages = dir.resolve("app/src/main/java").resolve(relative).resolve("Messages.java");
        return Files.isRegularFile(messages) ? messages : null;
    }

    /** How many keys in a language's file still carry the "to translate" comment. */
    private static int untranslated(Path file) {
        int n = 0;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                if (line.trim().equals(AddLanguage.TO_TRANSLATE)) n++;
            }
        } catch (IOException e) {
            return 0;
        }
        return n;
    }

    /** The tags in Messages.LANGUAGES, beside the bundles in the source tree; null when it is not found. */
    private static Set<String> listedLanguages(Path resources, Path dir) {
        Path messages = messagesJava(dir, resources);
        if (messages == null) return null;
        try {
            String source = new String(Files.readAllBytes(messages), StandardCharsets.UTF_8);
            Matcher m = AddLanguage.LANGUAGES.matcher(source);
            return m.find() ? new TreeSet<String>(quoted(m.group(2))) : null;
        } catch (IOException e) {
            return null;
        }
    }

    /** The strings in quotes in a piece of Java: "en", "es". */
    static List<String> quoted(String java) {
        List<String> found = new ArrayList<String>();
        Matcher tag = Pattern.compile("\"([^\"]+)\"").matcher(java);
        while (tag.find()) found.add(tag.group(1));
        return found;
    }

    private List<Check> checksOf(String area) {
        List<Check> of = new ArrayList<Check>();
        for (Check c : checks) if (c.area.equals(area)) of.add(c);
        return of;
    }

    /** The first file named {@code name} under {@code dir}, or null. */
    static Path find(Path dir, final String name) {
        if (!Files.isDirectory(dir)) return null;
        try (Stream<Path> files = Files.walk(dir)) {
            List<Path> found = new ArrayList<Path>();
            files.filter(f -> f.getFileName().toString().equals(name)).forEach(found::add);
            Collections.sort(found);
            return found.isEmpty() ? null : found.get(0);
        } catch (IOException e) {
            return null;
        }
    }

    /** A properties file, or null when there is none; ISO 8859-1 for gradle.properties, UTF-8 for the bundles. */
    static Properties properties(Path file) {
        if (!Files.isRegularFile(file)) return null;
        Properties p = new Properties();
        try {
            if (file.getFileName().toString().equals("gradle.properties")) {
                try (InputStream in = Files.newInputStream(file)) {
                    p.load(in);
                }
            } else {
                try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    p.load(in);
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            return null;
        }
        return p;
    }

    /** The feature version in a JDK's release file (JAVA_VERSION="21.0.1": 21; "1.8.0_392": 8), or 0. */
    static int feature(Path release) {
        try {
            for (String line : Files.readAllLines(release, StandardCharsets.ISO_8859_1)) {
                if (!line.startsWith("JAVA_VERSION=")) continue;
                String v = line.substring("JAVA_VERSION=".length()).replace("\"", "");
                if (v.startsWith("1.")) v = v.substring(2);
                Matcher m = Pattern.compile("^(\\d+)").matcher(v);
                return m.find() ? Integer.parseInt(m.group(1)) : 0;
            }
        } catch (IOException e) {
            return 0;
        }
        return 0;
    }

    private String exe(String tool) {
        return os.contains("win") ? tool + ".exe" : tool;
    }

    private boolean onPath(String tool) {
        String path = env.get("PATH");
        if (path == null) path = env.get("Path");
        if (path == null) return false;
        for (String d : path.split(File.pathSeparator)) {
            if (!d.isEmpty() && Files.isRegularFile(Paths.get(d, tool))) return true;
        }
        return false;
    }

    private boolean wix3Installed() {
        String programs = env.get("ProgramFiles(x86)");
        if (programs == null) return false;
        try (DirectoryStream<Path> dirs = Files.newDirectoryStream(Paths.get(programs), "WiX Toolset v3*")) {
            return dirs.iterator().hasNext();
        } catch (IOException e) {
            return false;
        }
    }

    /** {@code doctor [--dir <folder>] [--json]}: exit code 1 when there is a problem, not for warnings. */
    static int run(List<String> args, PrintStream out) throws Args.UsageException {
        Args a = Args.parse(args, new HashSet<String>(Arrays.asList("--json")),
                new HashSet<String>(Arrays.asList("--dir")));
        if (!a.words.isEmpty()) throw new Args.UsageException("doctor takes no words, only --dir and --json");
        Path dir = Paths.get(a.option("--dir") == null ? "." : a.option("--dir"));
        Doctor doctor = new Doctor(System.getProperty("os.name", ""), System.getenv());
        doctor.environment();
        boolean app = isApp(dir);
        if (app) doctor.app(dir);

        boolean ok = true;
        for (Check c : doctor.checks) if (c.status.equals(PROBLEM)) ok = false;
        if (a.has("--json")) {
            List<Object> list = Json.list();
            for (Check c : doctor.checks) list.add(Json.object("area", c.area, "status", c.status, "message", c.message));
            out.println(Json.write(Json.object("command", "doctor", "ok", ok, "dir", dir.toString(), "app", app,
                    "checks", list)));
        } else {
            for (Check c : doctor.checks) {
                String mark = c.status.equals(OK) ? "ok     " : c.status.equals(WARNING) ? "warning" : "PROBLEM";
                out.println(mark + "  " + pad(c.area) + c.message);
            }
            if (!app) out.println("\n" + dir.toAbsolutePath().normalize() + " is not an app's folder: only Java and the tools were checked.");
        }
        return ok ? Cimiento.OK : Cimiento.PROBLEMS;
    }

    private static String pad(String area) {
        StringBuilder s = new StringBuilder(area);
        while (s.length() < 14) s.append(' ');
        return s.toString();
    }
}
