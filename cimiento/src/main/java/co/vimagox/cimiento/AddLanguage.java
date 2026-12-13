package co.vimagox.cimiento;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * {@code cimiento add language <tag>}: the app's words in a new language, each key with its English words to translate,
 * and the language in {@code Messages.LANGUAGES}. Run again, it adds only the keys English has gained since.
 */
final class AddLanguage {

    /** A language, or a language and a region: fr, pt-BR. */
    private static final Pattern TAG = Pattern.compile("[a-z]{2,3}(-[A-Z]{2})?");
    static final Pattern LANGUAGES = Pattern.compile("(LANGUAGES\\s*=\\s*List\\.of\\()([^)]*)(\\))");
    /** The comment above a key whose words are still the English ones. */
    static final String TO_TRANSLATE = "# to translate";

    private AddLanguage() {
    }

    /** One file to write: its path in the app, and its new text; null text when it stays as it is. */
    static final class Edit {
        final Path file;
        final String text;
        final String what;
        /** The file is new. */
        final boolean create;

        Edit(Path file, String text, String what) {
            this.file = file;
            this.text = text;
            this.what = what;
            this.create = !Files.exists(file);
        }
    }

    /** What adding {@code tag} to the app in {@code dir} would write; nothing is written. */
    static List<Edit> plan(Path dir, String tag) throws IOException, Args.UsageException {
        Path base = Doctor.find(dir.resolve("app/src/main/resources"), "messages.properties");
        if (base == null) throw new Args.UsageException(dir + " has no app/src/main/resources/**/messages.properties");
        Path messages = Doctor.messagesJava(dir, base.getParent());
        if (messages == null) throw new Args.UsageException("no Messages.java beside the words in " + base.getParent());
        List<Edit> edits = new ArrayList<Edit>();

        Path file = base.resolveSibling("messages_" + tag.replace('-', '_') + ".properties");
        Map<String, String> english = ordered(base);
        if (!Files.exists(file)) {
            StringBuilder text = new StringBuilder("# The app's words in " + tag + ". Each \"" + TO_TRANSLATE
                    + "\" key still has the English words: translate them, then take the comment away.\n");
            for (Map.Entry<String, String> e : english.entrySet()) line(text, e.getKey(), e.getValue());
            edits.add(new Edit(file, text.toString(), english.size() + " keys to translate"));
        } else {
            Properties words = Doctor.properties(file);
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            StringBuilder more = new StringBuilder(text.isEmpty() || text.endsWith("\n") ? text : text + "\n");
            int added = 0;
            for (Map.Entry<String, String> e : english.entrySet()) {
                if (words != null && words.getProperty(e.getKey()) != null) continue;
                line(more, e.getKey(), e.getValue());
                added++;
            }
            if (added > 0) edits.add(new Edit(file, more.toString(), added + " new keys to translate"));
        }

        String source = new String(Files.readAllBytes(messages), StandardCharsets.UTF_8);
        Matcher m = LANGUAGES.matcher(source);
        if (!m.find()) throw new Args.UsageException(messages + " has no LANGUAGES = List.of(...)");
        List<String> listed = Doctor.quoted(m.group(2));
        if (!listed.contains(tag)) {
            String list = m.group(2).trim().isEmpty() ? "\"" + tag + "\"" : m.group(2) + ", \"" + tag + "\"";
            String edited = source.substring(0, m.start(2)) + list + source.substring(m.end(2));
            edits.add(new Edit(messages, edited, "lists " + tag + " in Messages.LANGUAGES"));
        }
        return edits;
    }

    private static void line(StringBuilder text, String key, String value) {
        text.append(TO_TRANSLATE).append('\n').append(key).append('=').append(escape(value)).append('\n');
    }

    /** A properties value as written: backslashes, line breaks and a leading space kept. */
    private static String escape(String value) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\\') out.append("\\\\");
            else if (c == '\n') out.append("\\n");
            else if (c == '\r') out.append("\\r");
            else if (c == '\t') out.append("\\t");
            else if (c == ' ' && i == 0) out.append("\\ ");
            else out.append(c);
        }
        return out.toString();
    }

    /** The keys of a properties file in the order they are written. */
    private static Map<String, String> ordered(Path file) throws IOException {
        final Map<String, String> keys = new LinkedHashMap<String, String>();
        Properties p = new Properties() {
            private static final long serialVersionUID = 1L;

            @Override
            public synchronized Object put(Object key, Object value) {
                keys.put((String) key, (String) value);
                return super.put(key, value);
            }
        };
        p.load(Files.newBufferedReader(file, StandardCharsets.UTF_8));
        return keys;
    }

    /** {@code add language <tag> [--dir <folder>] [--dry-run] [--json]} */
    static int run(List<String> args, PrintStream out) throws Args.UsageException, IOException {
        Args a = Args.parse(args, new HashSet<String>(Arrays.asList("--dry-run", "--json")),
                new HashSet<String>(Arrays.asList("--dir")));
        if (a.words.size() != 1) throw new Args.UsageException("add language takes one language tag: cimiento add language fr");
        String tag = a.words.get(0);
        if (!TAG.matcher(tag).matches()) {
            throw new Args.UsageException("'" + tag + "' is not a language tag as fr or pt-BR: a language in lower case,"
                    + " then a region in upper case if one");
        }
        if (tag.equals("en")) throw new Args.UsageException("English is the app's base language: it is already there");
        Path dir = Paths.get(a.option("--dir") == null ? "." : a.option("--dir"));
        if (!Doctor.isApp(dir)) throw new Args.UsageException(dir.toAbsolutePath().normalize() + " is not an app's folder");

        boolean dryRun = a.has("--dry-run");
        List<Edit> edits = plan(dir, tag);
        if (!dryRun) for (Edit e : edits) Files.write(e.file, e.text.getBytes(StandardCharsets.UTF_8));

        if (a.has("--json")) {
            List<Object> files = Json.list();
            for (Edit e : edits) files.add(Json.object("path", dir.relativize(e.file).toString().replace('\\', '/'),
                    "action", e.create ? "create" : "change", "change", e.what));
            out.println(Json.write(Json.object("command", "add language", "ok", true, "dryRun", dryRun,
                    "language", tag, "files", files)));
        } else if (edits.isEmpty()) {
            out.println("The app already has every key in " + tag + ": nothing to change.");
        } else {
            for (Edit e : edits) {
                String verb = e.create ? "created" : "changed";
                out.println((dryRun ? "would be " + verb : verb) + "  " + dir.relativize(e.file) + ": " + e.what);
            }
            if (!dryRun) out.println("Translate the keys marked \"" + TO_TRANSLATE + "\"; cimiento doctor counts what is left.");
        }
        return Cimiento.OK;
    }
}
