package co.vimagox.cimiento;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * {@code cimiento new app <name>}: a new app's repository, from the template, with the app's name, id and vendor. Run
 * again, it changes nothing; when a file in the folder differs from what it would write, it writes nothing.
 */
final class NewApp {

    private static final Pattern ID_PART = Pattern.compile("[a-z][a-z0-9_]*");
    private static final java.util.Set<String> KEYWORDS = new HashSet<String>(Arrays.asList("abstract", "assert",
            "boolean", "break", "byte", "case", "catch", "char", "class", "const", "continue", "default", "do",
            "double", "else", "enum", "extends", "false", "final", "finally", "float", "for", "goto", "if",
            "implements", "import", "instanceof", "int", "interface", "long", "native", "new", "null", "package",
            "private", "protected", "public", "return", "short", "static", "strictfp", "super", "switch",
            "synchronized", "this", "throw", "throws", "transient", "true", "try", "void", "volatile", "while", "var",
            "record", "yield", "sealed", "permits", "module", "exports", "requires", "open", "opens", "to", "uses",
            "provides", "with", "transitive"));

    /** One file of the new app, and what happens to it. */
    static final class Change {
        /** create: written; unchanged: already there, the same; conflict: already there, different. */
        final String action;
        final String path;
        final byte[] bytes;
        final boolean executable;

        Change(String action, String path, byte[] bytes, boolean executable) {
            this.action = action;
            this.path = path;
            this.bytes = bytes;
            this.executable = executable;
        }
    }

    private final String name;
    private final String slug;
    private final String id;
    private final String vendor;
    private final Path dir;

    NewApp(String name, String id, String vendor, Path dir) throws Args.UsageException {
        this.name = name.trim();
        if (this.name.isEmpty()) throw new Args.UsageException("the app needs a name");
        for (char c : this.name.toCharArray()) {
            if (c < 0x20 || "/\\:*?\"<>|$`{}".indexOf(c) >= 0) {
                throw new Args.UsageException("the app's name cannot hold '" + c + "': it names files and folders");
            }
        }
        this.slug = slug(this.name);
        if (slug.isEmpty() || !Character.isLetter(slug.charAt(0))) {
            throw new Args.UsageException("the app's name must start with a letter from a to z, for its folder and package: " + name);
        }
        this.id = id != null ? id : "com.example." + slug.replace("-", "");
        checkId(this.id);
        this.vendor = vendor != null ? vendor : Template.VENDOR;
        this.dir = dir != null ? dir : Paths.get(slug);
    }

    /** The name in lower case, words joined by dashes, accents taken off: "Café Notes" is cafe-notes. */
    static String slug(String name) {
        String plain = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
    }

    private static void checkId(String id) throws Args.UsageException {
        String[] parts = id.split("\\.", -1);
        if (parts.length < 2) throw new Args.UsageException("the id is a reversed domain and a name, as com.acme.notes: " + id);
        for (String part : parts) {
            if (!ID_PART.matcher(part).matches() || KEYWORDS.contains(part)) {
                throw new Args.UsageException("'" + part + "' in the id " + id
                        + " is not a package name: lower case letters, digits and _, starting with a letter");
            }
        }
    }

    Path dir() {
        return dir;
    }

    /** What making the app in its folder would do, file by file; nothing is written. */
    List<Change> plan() throws IOException {
        List<Change> changes = new ArrayList<Change>();
        for (String path : Template.paths()) {
            byte[] bytes = Template.read(path);
            if (Template.isText(path)) bytes = fill(path, new String(bytes, StandardCharsets.UTF_8)).getBytes(StandardCharsets.UTF_8);
            String target = target(path);
            Path file = dir.resolve(target);
            boolean executable = target.equals("gradlew");
            String action;
            if (!Files.exists(file)) action = "create";
            else if (Files.isRegularFile(file) && Arrays.equals(Files.readAllBytes(file), bytes)) action = "unchanged";
            else action = "conflict";
            changes.add(new Change(action, target, bytes, executable));
        }
        return changes;
    }

    /** Where a template file goes in the app: its own agent files' names, and the app's package. */
    String target(String path) {
        String target = path.replace(Template.PACKAGE.replace('.', '/') + "/", id.replace('.', '/') + "/");
        if (target.equals("AGENTS.template.md")) return "AGENTS.md";
        if (target.equals("CLAUDE.template.md")) return "CLAUDE.md";
        return target;
    }

    /** The template's text with the app's names in place of its own. */
    String fill(String path, String text) {
        boolean properties = path.endsWith(".properties");
        String n = properties ? escape(name) : name;
        String v = properties ? escape(vendor) : vendor;
        return text
                .replace(Template.PACKAGE.replace('.', '/'), id.replace('.', '/'))
                .replace(Template.PACKAGE, id)
                .replace(Template.NAME, n)
                .replace(Template.SLUG, slug)
                .replace("app.vendor=" + Template.VENDOR, "app.vendor=" + v);
    }

    /** A properties value: Gradle reads gradle.properties as ISO 8859-1, so anything else is a \\u escape. */
    static String escape(String value) {
        StringBuilder out = new StringBuilder();
        for (char c : value.toCharArray()) {
            if (c == '\\') out.append("\\\\");
            else if (c > 0x7e) out.append(String.format("\\u%04x", (int) c));
            else out.append(c);
        }
        return out.toString();
    }

    /** Writes the files to create; none when one is in conflict. Returns whether it wrote (or would write) them. */
    static boolean apply(Path dir, List<Change> changes, boolean dryRun) throws IOException {
        for (Change c : changes) if (c.action.equals("conflict")) return false;
        if (dryRun) return true;
        for (Change c : changes) {
            if (!c.action.equals("create")) continue;
            Path file = dir.resolve(c.path);
            if (file.getParent() != null) Files.createDirectories(file.getParent());
            Files.write(file, c.bytes);
            if (c.executable) {
                File f = file.toFile();
                if (!f.setExecutable(true, false)) throw new IOException("Could not make " + file + " executable");
            }
        }
        return true;
    }

    /** {@code new app <name> [--dir <folder>] [--id <id>] [--vendor <vendor>] [--dry-run] [--json]} */
    static int run(List<String> args, PrintStream out, PrintStream err) throws Args.UsageException, IOException {
        Args a = Args.parse(args, new HashSet<String>(Arrays.asList("--dry-run", "--json")),
                new HashSet<String>(Arrays.asList("--dir", "--id", "--vendor")));
        if (a.words.size() != 1) throw new Args.UsageException("new app takes one name: cimiento new app \"Field Notes\"");
        String dirOption = a.option("--dir");
        NewApp app = new NewApp(a.words.get(0), a.option("--id"), a.option("--vendor"),
                dirOption == null ? null : Paths.get(dirOption));
        boolean dryRun = a.has("--dry-run");
        List<Change> changes = app.plan();
        boolean ok = apply(app.dir, changes, dryRun);

        int created = 0;
        List<String> conflicts = new ArrayList<String>();
        for (Change c : changes) {
            if (c.action.equals("create")) created++;
            if (c.action.equals("conflict")) conflicts.add(c.path);
        }
        if (a.has("--json")) {
            List<Object> files = Json.list();
            for (Change c : changes) files.add(Json.object("path", c.path, "action", c.action));
            Map<String, Object> result = Json.object("command", "new app", "ok", ok, "dryRun", dryRun,
                    "dir", app.dir.toString(), "name", app.name, "id", app.id, "files", files);
            out.println(Json.write(result));
        } else if (!ok) {
            err.println("cimiento: " + app.dir + " already holds files that differ from a new app's; nothing was written:");
            for (String path : conflicts) err.println("  " + path);
            err.println("Choose another folder with --dir, or move these files away.");
        } else {
            for (Change c : changes) if (c.action.equals("create")) out.println((dryRun ? "would create  " : "created  ") + c.path);
            if (created == 0) out.println(app.dir + " already holds the app " + app.name + ": nothing to change.");
            else if (dryRun) out.println(created + " files would be made in " + app.dir + ".");
            else {
                out.println();
                out.println(app.name + " (" + app.id + ") is in " + app.dir + ". Next:");
                out.println("  cd " + app.dir);
                out.println("  ./gradlew :app:run          the app");
                out.println("  cimiento doctor             what is left to make it yours");
            }
        }
        return ok ? Cimiento.OK : Cimiento.PROBLEMS;
    }
}
