package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class McpTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private final Mcp mcp = new Mcp(new ByteArrayInputStream(new byte[0]), System.out, new PrintStream(new ByteArrayOutputStream()));

    private Map<?, ?> ask(String method, String params) {
        Object reply = mcp.handle("{\"jsonrpc\":\"2.0\",\"id\":7,\"method\":\"" + method + "\",\"params\":" + params + "}");
        Map<?, ?> m = (Map<?, ?>) Json.parse(Json.write(reply));
        assertEquals(7L, m.get("id"));
        return m;
    }

    private Map<?, ?> result(String method, String params) {
        Map<?, ?> m = ask(method, params);
        assertNull(String.valueOf(m.get("error")), m.get("error"));
        return (Map<?, ?>) m.get("result");
    }

    private Map<?, ?> call(String tool, String arguments) {
        return result("tools/call", "{\"name\":\"" + tool + "\",\"arguments\":" + arguments + "}");
    }

    private static String text(Map<?, ?> called) {
        return (String) ((Map<?, ?>) ((List<?>) called.get("content")).get(0)).get("text");
    }

    private String json(String path) {
        return Json.write(temp.getRoot().toPath().resolve(path).toString());
    }

    @Test
    public void startsWithTheVersionAskedAndOffersToolsAndTheGuide() {
        Map<?, ?> r = result("initialize", "{\"protocolVersion\":\"2025-06-18\",\"capabilities\":{}}");
        assertEquals("2025-06-18", r.get("protocolVersion"));
        assertEquals("cimiento", ((Map<?, ?>) r.get("serverInfo")).get("name"));
        assertThat((String) r.get("instructions"), containsString("guide"));
        assertEquals("2025-11-25", result("initialize", "{\"protocolVersion\":\"1999-01-01\"}").get("protocolVersion"));
    }

    @Test
    public void notificationsGetNoAnswer() {
        assertNull(mcp.handle("{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}"));
    }

    @Test
    public void listsEveryCommandAsATool() {
        List<String> names = new ArrayList<String>();
        for (Object t : (List<?>) result("tools/list", "{}").get("tools")) names.add((String) ((Map<?, ?>) t).get("name"));
        assertEquals("[guide, new_app, add_language, doctor, package]", names.toString());
    }

    @Test
    public void theGuideIsAToolAndAResource() throws Exception {
        assertEquals(Guide.text(), text(call("guide", "{}")));
        Map<?, ?> listed = (Map<?, ?>) ((List<?>) result("resources/list", "{}").get("resources")).get(0);
        assertEquals(Mcp.GUIDE_URI, listed.get("uri"));
        Map<?, ?> read = (Map<?, ?>) ((List<?>) result("resources/read", "{\"uri\":\"cimiento://guide\"}").get("contents")).get(0);
        assertEquals(Guide.text(), read.get("text"));
    }

    @Test
    public void makesAnAppAddsALanguageAndChecksIt() throws Exception {
        String dir = json("notes");
        Map<?, ?> dry = call("new_app", "{\"name\":\"Field Notes\",\"dir\":" + dir + ",\"id\":\"com.acme.notes\",\"dry_run\":true}");
        assertFalse((Boolean) dry.get("isError"));
        assertFalse(Files.exists(temp.getRoot().toPath().resolve("notes")));

        Map<?, ?> made = call("new_app", "{\"name\":\"Field Notes\",\"dir\":" + dir + ",\"id\":\"com.acme.notes\",\"vendor\":\"Acme\"}");
        assertFalse((Boolean) made.get("isError"));
        assertThat(text(made), startsWith("{\"command\":\"new app\""));
        Path app = temp.getRoot().toPath().resolve("notes");
        assertTrue(Files.isRegularFile(app.resolve("gradle.properties")));

        Map<?, ?> added = call("add_language", "{\"tag\":\"fr\",\"dir\":" + dir + "}");
        assertFalse(text(added), (Boolean) added.get("isError"));
        assertTrue(Files.isRegularFile(app.resolve("app/src/main/resources/com/acme/notes/messages_fr.properties")));

        Map<?, ?> doctor = call("doctor", "{\"dir\":" + dir + "}");
        assertFalse(text(doctor), (Boolean) doctor.get("isError"));
        assertThat(text(doctor), containsString("to translate"));
    }

    @Test
    public void aWrongCallIsTheToolsErrorWithTheReason() {
        Map<?, ?> r = call("add_language", "{\"tag\":\"fr\",\"dir\":" + json("nothing") + "}");
        assertTrue((Boolean) r.get("isError"));
        assertThat(text(r), containsString("cimiento:"));
    }

    @Test
    public void unknownToolsAndArgumentsAreRefused() {
        assertEquals(-32602L, ((Map<?, ?>) ask("tools/call", "{\"name\":\"sign\"}").get("error")).get("code"));
        assertEquals(-32602L, ((Map<?, ?>) ask("tools/call", "{\"name\":\"doctor\",\"arguments\":{\"force\":true}}")
                .get("error")).get("code"));
        assertEquals(-32602L, ((Map<?, ?>) ask("tools/call", "{\"name\":\"new_app\",\"arguments\":{}}").get("error")).get("code"));
        assertEquals(-32601L, ((Map<?, ?>) ask("nothing/here", "{}").get("error")).get("code"));
    }

    @Test
    public void stdoutCarriesOnlyTheProtocol() throws Exception {
        String lines = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}\n"
                + "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}\n"
                + "\n"
                + "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"doctor\",\"arguments\":{\"dir\":"
                + json("") + "}}}\n"
                + "not json\n";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Mcp server = new Mcp(new ByteArrayInputStream(lines.getBytes(StandardCharsets.UTF_8)), new PrintStream(out, true, "UTF-8"),
                new PrintStream(new ByteArrayOutputStream()));
        assertEquals(Cimiento.OK, server.serve());
        String[] replies = out.toString("UTF-8").split("\n");
        assertEquals(3, replies.length);
        for (String r : replies) assertEquals("2.0", ((Map<?, ?>) Json.parse(r)).get("jsonrpc"));
        assertEquals(-32700L, ((Map<?, ?>) ((Map<?, ?>) Json.parse(replies[2])).get("error")).get("code"));
    }

    @Test
    public void aLongLogKeepsItsEnd() {
        StringBuilder log = new StringBuilder();
        for (int i = 0; i < 2000; i++) log.append("line ").append(i).append('\n');
        String tail = Mcp.tail(log.toString());
        assertThat(tail, startsWith("...\nline "));
        assertTrue(tail.endsWith("line 1999\n"));
        assertTrue(tail.length() <= Mcp.LOG + 4);
    }
}
