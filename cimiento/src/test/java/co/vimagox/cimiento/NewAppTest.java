package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class NewAppTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();

    private int run(String... args) {
        out.reset();
        err.reset();
        return Cimiento.run(args, new PrintStream(out), new PrintStream(err));
    }

    private String out() throws Exception {
        return out.toString("UTF-8");
    }

    private Path dir() {
        return temp.getRoot().toPath().resolve("field-notes");
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(dir().resolve(path)), StandardCharsets.UTF_8);
    }

    private int newApp(String... more) {
        String[] args = new String[5 + more.length];
        args[0] = "new";
        args[1] = "app";
        args[2] = "Field Notes";
        args[3] = "--dir";
        args[4] = dir().toString();
        System.arraycopy(more, 0, args, 5, more.length);
        return run(args);
    }

    @Test
    public void theAppGetsItsNameIdAndPackage() throws Exception {
        assertEquals(Cimiento.OK, newApp("--id", "com.acme.notes", "--vendor", "Acme"));

        Properties p = new Properties();
        p.load(Files.newInputStream(dir().resolve("gradle.properties")));
        assertEquals("Field Notes", p.getProperty("app.name"));
        assertEquals("com.acme.notes", p.getProperty("app.id"));
        assertEquals("Acme", p.getProperty("app.vendor"));
        assertThat(read("settings.gradle.kts"), containsString("rootProject.name = \"field-notes\""));
        assertThat(read("app/build.gradle.kts"), containsString("com.acme.notes.Main"));
        assertThat(read("app/src/main/java/com/acme/notes/App.java"), containsString("package com.acme.notes;"));
        assertThat(read("app/src/main/java/com/acme/notes/Messages.java"), containsString("\"com.acme.notes.messages\""));
        assertTrue(Files.isRegularFile(dir().resolve("app/src/main/resources/com/acme/notes/messages_es.properties")));
        assertTrue(Files.isRegularFile(dir().resolve("brand/icon.png")));
        assertTrue(Files.isRegularFile(dir().resolve(".gitignore")));
        assertTrue(Files.isRegularFile(dir().resolve("gradle/wrapper/gradle-wrapper.jar")));
        assertThat(read("AGENTS.md"), containsString("# AGENTS.md"));
        assertFalse(Files.exists(dir().resolve("AGENTS.template.md")));
        assertFalse(Files.exists(dir().resolve("app/src/main/java/com/example")));
        assertTrue(new File(dir().toFile(), "gradlew").canExecute());
    }

    @Test
    public void noFileKeepsTheTemplatesNames() throws Exception {
        newApp("--id", "com.acme.notes");
        try (java.util.stream.Stream<Path> files = Files.walk(dir())) {
            for (Path file : (Iterable<Path>) files::iterator) {
                if (!Files.isRegularFile(file) || !Template.isText(file.toString())) continue;
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                assertThat(file.toString(), text, not(containsString("com.example")));
                assertThat(file.toString(), text, not(containsString("My App")));
                assertThat(file.toString(), text, not(containsString("my-app")));
            }
        }
    }

    @Test
    public void runTwiceTheSecondChangesNothing() throws Exception {
        assertEquals(Cimiento.OK, newApp());
        assertEquals(Cimiento.OK, newApp());
        assertThat(out(), containsString("nothing to change"));
        assertEquals(Cimiento.OK, newApp("--json"));
        assertThat(out(), not(containsString("\"create\"")));
    }

    @Test
    public void aDryRunWritesNothing() throws Exception {
        assertEquals(Cimiento.OK, newApp("--dry-run"));
        assertThat(out(), containsString("would create  gradle.properties"));
        assertFalse(Files.exists(dir()));
    }

    @Test
    public void aFileThatDiffersStopsEverything() throws Exception {
        Files.createDirectories(dir());
        Files.write(dir().resolve("README.md"), "mine\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(Cimiento.PROBLEMS, newApp());
        assertThat(err.toString("UTF-8"), containsString("README.md"));
        assertFalse(Files.exists(dir().resolve("gradle.properties")));
        assertEquals("mine\n", read("README.md"));
    }

    @Test
    public void withoutAnIdTheAppGetsAnExampleOne() throws Exception {
        assertEquals(Cimiento.OK, newApp("--json"));
        assertThat(out(), containsString("\"id\":\"com.example.fieldnotes\""));
        assertTrue(Files.isRegularFile(dir().resolve("app/src/main/java/com/example/fieldnotes/Main.java")));
    }

    @Test
    public void aNameOutsideAsciiIsEscapedForGradle() throws Exception {
        assertEquals(Cimiento.OK, run("new", "app", "Café Notes", "--dir", dir().toString()));
        assertThat(read("gradle.properties"), containsString("app.name=Caf\\u00e9 Notes"));
        assertThat(read("README.md"), containsString("# Café Notes"));
    }

    @Test
    public void wrongIdsAndNamesAreUsageErrors() {
        assertEquals(Cimiento.USAGE, newApp("--id", "notes"));
        assertEquals(Cimiento.USAGE, newApp("--id", "com.acme.class"));
        assertEquals(Cimiento.USAGE, newApp("--id", "com.Acme.notes"));
        assertEquals(Cimiento.USAGE, run("new", "app", "a/b"));
        assertEquals(Cimiento.USAGE, run("new", "app", "42"));
        assertEquals(Cimiento.USAGE, run("new", "app"));
        assertEquals(Cimiento.USAGE, run("new", "library", "x"));
        assertFalse(Files.exists(dir()));
    }

    @Test
    public void accentsLeaveTheFolderNameButNotTheLetter() {
        assertEquals("cafe-senor-notes", NewApp.slug("Café Señor  Notes!"));
    }
}
