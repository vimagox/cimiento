package co.vimagox.cimiento;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/** What package checks and would run; CI runs it for real on a new app. */
public class PackageTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final ByteArrayOutputStream err = new ByteArrayOutputStream();
    private Path app;

    @Before
    public void newApp() {
        app = temp.getRoot().toPath().resolve("notes");
        assertEquals(Cimiento.OK, run("new", "app", "Notes", "--id", "com.acme.notes", "--dir", app.toString()));
    }

    private int run(String... args) {
        out.reset();
        err.reset();
        return Cimiento.run(args, new PrintStream(out), new PrintStream(err));
    }

    @Test
    public void aDryRunNamesTheBuildAndTheInstallers() throws Exception {
        assertEquals(Cimiento.OK, run("package", "--dir", app.toString(), "--dry-run", "--type", "deb"));
        assertThat(out.toString("UTF-8"), containsString(":app:package -Pinstaller.types=deb"));
        assertThat(out.toString("UTF-8"), containsString("would make  deb"));
    }

    @Test
    public void aVersionNoInstallerTakesStopsItFirst() throws Exception {
        Path properties = app.resolve("gradle.properties");
        String p = new String(Files.readAllBytes(properties), StandardCharsets.ISO_8859_1);
        Files.write(properties, p.replace("version=1.0.0", "version=0.3").getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(Cimiento.PROBLEMS, run("package", "--dir", app.toString(), "--json"));
        assertThat(out.toString("UTF-8"), containsString("\"ok\":false"));
        assertThat(out.toString("UTF-8"), containsString("version 0.3"));
    }

    @Test
    public void outsideAnAppItIsAUsageError() {
        assertEquals(Cimiento.USAGE, run("package", "--dir", temp.getRoot().getPath()));
    }

    @Test
    public void eachSystemHasItsOwnInstallers() {
        assertEquals(Arrays.asList("dmg"), Package.defaultTypes("Mac OS X"));
        assertEquals(Arrays.asList("msi"), Package.defaultTypes("Windows 11"));
        assertEquals(Arrays.asList("deb", "rpm"), Package.defaultTypes("Linux"));
        assertThat(Package.command(app, "Windows 11", null).toString(), containsString("gradlew.bat"));
    }
}
