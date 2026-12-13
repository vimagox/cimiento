package co.vimagox.cimiento;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * {@code cimiento mcp}: Cimiento's commands as the tools of a Model Context Protocol server, a JSON-RPC message a line
 * on stdin and stdout, for agents. Each tool runs the command of the same name with {@code --json}, so an agent sees
 * what a person sees; stdout carries nothing but the protocol. The guide is a tool and a resource.
 */
final class Mcp {

    static final List<String> PROTOCOLS = Arrays.asList("2025-11-25", "2025-06-18", "2025-03-26", "2024-11-05");
    static final String GUIDE_URI = "cimiento://guide";
    static final String INSTRUCTIONS = String.join("\n",
            "Cimiento makes JavaFX apps from its template: a main window, settings, a splash screen, translations and",
            "installers. Read the guide first. Start an app with new_app, run doctor after each change, add a language",
            "with add_language and build the installers with package. Use dry_run to see what a tool would change; a",
            "second run changes nothing. Releasing is a person's: the installers are not signed, and no tool signs them.");
    /** The most of a command's log a result carries: the end, where a build says what failed. */
    static final int LOG = 8000;

    private final BufferedReader in;
    private final PrintStream out;
    private final PrintStream log;

    Mcp(InputStream in, PrintStream out, PrintStream log) {
        this.in = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        this.out = out;
        this.log = log;
    }

    /** {@code mcp}: takes nothing. */
    static int run(List<String> args, InputStream in, PrintStream out, PrintStream err) throws Args.UsageException, IOException {
        Args a = Args.parse(args, Collections.<String>emptySet(), Collections.<String>emptySet());
        if (!a.words.isEmpty()) throw new Args.UsageException("mcp takes nothing: an agent starts it and talks on stdin");
        return new Mcp(in, new PrintStream(out, true, "UTF-8"), err).serve();
    }

    /** Answers messages until stdin ends. */
    int serve() throws IOException {
        log.println("Cimiento's MCP server is reading stdin");
        String line;
        while ((line = in.readLine()) != null) {
            if (line.trim().isEmpty()) continue;
            Object reply = handle(line);
            if (reply != null) {
                out.print(Json.write(reply));
                out.print('\n');
                out.flush();
            }
        }
        return Cimiento.OK;
    }

    /** The answer to one message, or null for a notification. */
    Object handle(String line) {
        Object message;
        try {
            message = Json.parse(line);
        } catch (IllegalArgumentException e) {
            return error(null, -32700, "Not JSON: " + e.getMessage());
        }
        if (!(message instanceof Map)) return error(null, -32600, "A message is a JSON object");
        Map<?, ?> m = (Map<?, ?>) message;
        Object id = m.get("id");
        boolean notification = !m.containsKey("id");
        Object method = m.get("method");
        if (!(method instanceof String)) return notification ? null : error(id, -32600, "No method");
        Map<?, ?> params = m.get("params") instanceof Map ? (Map<?, ?>) m.get("params") : Collections.emptyMap();
        try {
            Object result;
            if (method.equals("initialize")) result = initialize(params);
            else if (method.equals("ping")) result = Json.object();
            else if (method.equals("tools/list")) result = Json.object("tools", tools());
            else if (method.equals("tools/call")) result = call(params);
            else if (method.equals("resources/list")) result = Json.object("resources", resources());
            else if (method.equals("resources/read")) result = read(params);
            else if (notification) return null; // notifications/initialized, notifications/cancelled
            else return error(id, -32601, "No method " + method);
            return notification ? null : Json.object("jsonrpc", "2.0", "id", id, "result", result);
        } catch (Args.UsageException e) {
            return error(id, -32602, e.getMessage());
        } catch (Exception e) {
            log.println("cimiento mcp: " + method + ": " + e);
            return error(id, -32603, String.valueOf(e));
        }
    }

    private static Map<String, Object> error(Object id, int code, String message) {
        return Json.object("jsonrpc", "2.0", "id", id, "error", Json.object("code", code, "message", message));
    }

    private static Map<String, Object> initialize(Map<?, ?> params) {
        Object asked = params.get("protocolVersion");
        return Json.object(
                "protocolVersion", PROTOCOLS.contains(asked) ? asked : PROTOCOLS.get(0),
                "capabilities", Json.object(
                        "tools", Json.object("listChanged", false),
                        "resources", Json.object("listChanged", false)),
                "serverInfo", Json.object("name", "cimiento", "title", "Cimiento", "version", Cimiento.version()),
                "instructions", INSTRUCTIONS);
    }

    // ----- tools -----

    private static Map<String, Object> tool(String name, String title, String description, boolean readOnly,
            Map<String, Object> properties, String... required) {
        Map<String, Object> schema = Json.object("type", "object", "properties", properties);
        if (required.length > 0) schema.put("required", Arrays.asList(required));
        return Json.object("name", name, "title", title, "description", description, "inputSchema", schema,
                "annotations", Json.object("readOnlyHint", readOnly, "destructiveHint", false, "idempotentHint", true,
                        "openWorldHint", false));
    }

    /** Properties from name, type and description triples. */
    private static Map<String, Object> props(String... nameTypeDescription) {
        Map<String, Object> m = Json.object();
        for (int i = 0; i < nameTypeDescription.length; i += 3) {
            m.put(nameTypeDescription[i], Json.object("type", nameTypeDescription[i + 1],
                    "description", nameTypeDescription[i + 2]));
        }
        return m;
    }

    private static final String DIR = "The app's folder, from the server's working folder; that folder by default.";
    private static final String DRY_RUN = "Only say what would change.";

    static List<Object> tools() {
        List<Object> t = Json.list();
        t.add(tool("guide", "Read the guide",
                "How to make and work on an app with Cimiento, and the rules it keeps: read it first.", true, props()));
        t.add(tool("new_app", "Start an app",
                "Writes a new app's repository from Cimiento's template: its name, id and vendor filled in. Run again, it "
                        + "changes nothing; when the folder holds a file that differs, it writes nothing and names the file.",
                false,
                props("name", "string", "The app's name, as its windows and installers show it, such as Field Notes.",
                        "dir", "string", "The folder to make; the name in lower case with dashes by default.",
                        "id", "string", "A reversed domain and a name, such as com.acme.notes: the app's package.",
                        "vendor", "string", "Who makes the app, as installers show it.",
                        "dry_run", "boolean", DRY_RUN),
                "name"));
        t.add(tool("add_language", "Add a language",
                "Adds the app's words in a language: its messages file, every key in English under a '# to translate' "
                        + "comment, and the tag in Messages.LANGUAGES. Run again, it adds only the keys English has gained.",
                false,
                props("tag", "string", "A language, or a language and a region: fr, pt-BR.",
                        "dir", "string", DIR,
                        "dry_run", "boolean", DRY_RUN),
                "tag"));
        t.add(tool("doctor", "Check the app and this system",
                "What is missing or out of date: the Java Gradle runs on, the tools the installers need on this system, "
                        + "the app's names and version, its icon, and its translations key by key. Only reads.",
                true,
                props("dir", "string", DIR)));
        t.add(tool("package", "Build the installers",
                "Builds the app's installers for this system with the app's own build (./gradlew :app:package); they "
                        + "are not signed. Refuses, and says why, when doctor finds a problem that would make them fail. "
                        + "Takes minutes the first time.",
                false,
                props("dir", "string", DIR,
                        "type", "string", "The installer types, comma separated: dmg, pkg, msi, exe, deb, rpm. This "
                                + "system's own by default.",
                        "dry_run", "boolean", DRY_RUN)));
        return t;
    }

    private Map<String, Object> call(Map<?, ?> params) throws Args.UsageException, IOException {
        Object name = params.get("name");
        Map<?, ?> a = params.get("arguments") instanceof Map ? (Map<?, ?>) params.get("arguments") : Collections.emptyMap();
        List<String> argv = new ArrayList<String>();
        if ("guide".equals(name)) {
            check(a);
            return result(Guide.text(), false);
        } else if ("new_app".equals(name)) {
            check(a, "name", "dir", "id", "vendor", "dry_run");
            argv.addAll(Arrays.asList("new", "app", text(a, "name", true)));
            option(argv, a, "dir");
            option(argv, a, "id");
            option(argv, a, "vendor");
        } else if ("add_language".equals(name)) {
            check(a, "tag", "dir", "dry_run");
            argv.addAll(Arrays.asList("add", "language", text(a, "tag", true)));
            option(argv, a, "dir");
        } else if ("doctor".equals(name)) {
            check(a, "dir");
            argv.add("doctor");
            option(argv, a, "dir");
        } else if ("package".equals(name)) {
            check(a, "dir", "type", "dry_run");
            argv.add("package");
            option(argv, a, "dir");
            option(argv, a, "type");
        } else {
            throw new Args.UsageException("No tool " + name);
        }
        Object dryRun = a.get("dry_run");
        if (dryRun != null && !(dryRun instanceof Boolean)) throw new Args.UsageException("dry_run is true or false");
        if (Boolean.TRUE.equals(dryRun)) argv.add("--dry-run");
        argv.add("--json");

        ByteArrayOutputStream said = new ByteArrayOutputStream();
        ByteArrayOutputStream logged = new ByteArrayOutputStream();
        int code = Cimiento.run(argv.toArray(new String[0]), utf8(said), utf8(logged));
        String result = new String(said.toByteArray(), StandardCharsets.UTF_8).trim();
        String complaint = tail(new String(logged.toByteArray(), StandardCharsets.UTF_8).trim());
        // a doctor that finds problems has done its work: they are its answer, not the tool's failure
        boolean error = "doctor".equals(name) ? code != Cimiento.OK && code != Cimiento.PROBLEMS : code != Cimiento.OK;
        if (result.isEmpty()) return result(complaint, true);
        if (error && !complaint.isEmpty()) return result(result + "\n\n" + complaint, true);
        return result(result, error);
    }

    private static PrintStream utf8(ByteArrayOutputStream bytes) throws UnsupportedEncodingException {
        return new PrintStream(bytes, true, "UTF-8");
    }

    /** The end of a long log. */
    static String tail(String log) {
        if (log.length() <= LOG) return log;
        int from = log.indexOf('\n', log.length() - LOG);
        return "...\n" + log.substring(from < 0 ? log.length() - LOG : from + 1);
    }

    /** Refuses arguments the tool does not take, as the command line refuses unknown options. */
    private static void check(Map<?, ?> a, String... names) throws Args.UsageException {
        HashSet<String> known = new HashSet<String>(Arrays.asList(names));
        for (Object k : a.keySet()) {
            if (!known.contains(String.valueOf(k))) throw new Args.UsageException("The tool takes no argument " + k);
        }
    }

    private static void option(List<String> argv, Map<?, ?> a, String name) throws Args.UsageException {
        String v = text(a, name, false);
        if (v != null) argv.addAll(Arrays.asList("--" + name, v));
    }

    private static String text(Map<?, ?> a, String name, boolean required) throws Args.UsageException {
        Object v = a.get(name);
        if (v == null || String.valueOf(v).trim().isEmpty()) {
            if (required) throw new Args.UsageException("The tool needs " + name);
            return null;
        }
        if (!(v instanceof String)) throw new Args.UsageException(name + " is text");
        return (String) v;
    }

    private static Map<String, Object> result(String text, boolean error) {
        List<Object> content = Json.list();
        content.add(Json.object("type", "text", "text", text));
        return Json.object("content", content, "isError", error);
    }

    // ----- resources -----

    static List<Object> resources() {
        List<Object> r = Json.list();
        r.add(Json.object("uri", GUIDE_URI, "name", "guide", "title", "Cimiento: the guide",
                "description", "How to make and work on an app with Cimiento; the same text as cimiento guide.",
                "mimeType", "text/markdown"));
        return r;
    }

    private static Map<String, Object> read(Map<?, ?> params) throws Args.UsageException, IOException {
        if (!GUIDE_URI.equals(params.get("uri"))) throw new Args.UsageException("No resource " + params.get("uri"));
        List<Object> contents = Json.list();
        contents.add(Json.object("uri", GUIDE_URI, "mimeType", "text/markdown", "text", Guide.text()));
        return Json.object("contents", contents);
    }
}
