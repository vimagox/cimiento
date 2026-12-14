package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.Properties;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AddLanguageTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private Path app;
    private static final String WORDS = "app/src/main/resources/com/acme/notes/";
    private static final String MESSAGES = "app/src/main/java/com/acme/notes/Messages.java";

    @Before
    public void newApp() {
        app = temp.getRoot().toPath().resolve("notes");
        assertEquals(Cimiento.OK, Cimiento.run(new String[] {"new", "app", "Notes", "--id", "com.acme.notes",
                "--vendor", "Acme", "--dir", app.toString()}, new PrintStream(out), System.err));
    }

    private int run(String... args) {
        out.reset();
        String[] all = Arrays.copyOf(args, args.length + 2);
        all[args.length] = "--dir";
        all[args.length + 1] = app.toString();
        return Cimiento.run(all, new PrintStream(out), new PrintStream(new ByteArrayOutputStream()));
    }

    private String read(String path) throws Exception {
        return new String(Files.readAllBytes(app.resolve(path)), StandardCharsets.UTF_8);
    }

    @Test
    public void aLanguageGetsEveryKeyToTranslateAndIsListed() throws Exception {
        assertEquals(Cimiento.OK, run("add", "language", "pt-BR"));
        Properties english = Doctor.properties(app.resolve(WORDS + "messages.properties"));
        Properties words = Doctor.properties(app.resolve(WORDS + "messages_pt_BR.properties"));
        assertEquals(english, words);
        assertThat(read(WORDS + "messages_pt_BR.properties"), containsString("# to translate\nmenu.file=File\n"));
        assertThat(read(MESSAGES), containsString("List.of(\"en\", \"es\", \"pt-BR\")"));
    }

    @Test
    public void runTwiceTheSecondChangesNothing() throws Exception {
        run("add", "language", "fr");
        String words = read(WORDS + "messages_fr.properties");
        String messages = read(MESSAGES);
        assertEquals(Cimiento.OK, run("add", "language", "fr"));
        assertThat(out.toString("UTF-8"), containsString("nothing to change"));
        assertEquals(words, read(WORDS + "messages_fr.properties"));
        assertEquals(messages, read(MESSAGES));
    }

    @Test
    public void aLanguageThatIsThereGetsOnlyTheKeysEnglishGained() throws Exception {
        Files.write(app.resolve(WORDS + "messages.properties"),
                (read(WORDS + "messages.properties") + "main.welcome=Welcome\n").getBytes(StandardCharsets.UTF_8));
        String spanish = read(WORDS + "messages_es.properties");
        assertEquals(Cimiento.OK, run("add", "language", "es"));
        assertEquals(spanish + "# to translate\nmain.welcome=Welcome\n", read(WORDS + "messages_es.properties"));
        assertThat(read(MESSAGES), containsString("List.of(\"en\", \"es\")"));
    }

    @Test
    public void aDryRunWritesNothing() throws Exception {
        assertEquals(Cimiento.OK, run("add", "language", "fr", "--dry-run"));
        assertThat(out.toString("UTF-8"), containsString("would be created"));
        assertFalse(Files.exists(app.resolve(WORDS + "messages_fr.properties")));
        assertThat(read(MESSAGES), not(containsString("\"fr\"")));
    }

    @Test
    public void doctorCountsWhatIsLeftToTranslate() throws Exception {
        run("add", "language", "fr");
        java.util.Properties english = new java.util.Properties();
        try (java.io.Reader r = Files.newBufferedReader(app.resolve(WORDS + "messages.properties"), StandardCharsets.UTF_8)) {
            english.load(r);
        }
        Doctor d = new Doctor("Mac OS X", Collections.<String, String>emptyMap());
        d.app(app);
        boolean warned = false;
        for (Doctor.Check c : d.checks()) {
            assertFalse(c.message, c.status.equals(Doctor.PROBLEM));
            if (c.area.equals("translations") && c.status.equals(Doctor.WARNING)) {
                assertThat(c.message, containsString("fr: " + english.size() + " keys still marked"));
                warned = true;
            }
        }
        assertTrue(warned);
    }

    @Test
    public void wrongTagsAreUsageErrors() {
        assertEquals(Cimiento.USAGE, run("add", "language", "en"));
        assertEquals(Cimiento.USAGE, run("add", "language", "FR"));
        assertEquals(Cimiento.USAGE, run("add", "language", "pt_BR"));
        assertEquals(Cimiento.USAGE, run("add", "language", "zh-Hant"));
        assertEquals(Cimiento.USAGE, run("add", "theme", "dark"));
    }
}
