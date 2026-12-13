package co.vimagox.cimiento;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class DoctorTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private Path app;

    @Before
    public void newApp() {
        app = temp.getRoot().toPath().resolve("notes");
        int code = Cimiento.run(new String[] {"new", "app", "Notes", "--id", "com.acme.notes", "--vendor", "Acme",
                "--dir", app.toString()}, new PrintStream(new ByteArrayOutputStream()), System.err);
        assertEquals(Cimiento.OK, code);
    }

    private Doctor appDoctor() {
        Doctor d = new Doctor("Mac OS X", Collections.<String, String>emptyMap());
        d.app(app);
        return d;
    }

    private static String find(Doctor d, String area, String status) {
        StringBuilder s = new StringBuilder();
        for (Doctor.Check c : d.checks()) if (c.area.equals(area) && c.status.equals(status)) s.append(c.message).append('\n');
        return s.toString();
    }

    private void write(String path, String text) throws Exception {
        Files.write(app.resolve(path), text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void aNewAppIsWell() {
        Doctor d = appDoctor();
        for (Doctor.Check c : d.checks()) assertEquals(c.area + ": " + c.message, Doctor.OK, c.status);
        assertTrue(find(d, "translations", Doctor.OK).contains("es: every key"));
    }

    @Test
    public void aMissingTranslationIsAProblem() throws Exception {
        String es = "app/src/main/resources/com/acme/notes/messages_es.properties";
        String text = new String(Files.readAllBytes(app.resolve(es)), StandardCharsets.UTF_8);
        write(es, text.replaceAll("(?m)^menu\\.file\\.quit=.*\\n", ""));
        assertTrue(find(appDoctor(), "translations", Doctor.PROBLEM).contains("menu.file.quit"));
    }

    @Test
    public void aBundleTheLanguagesDoNotListIsAProblem() throws Exception {
        String base = "app/src/main/resources/com/acme/notes/";
        Files.copy(app.resolve(base + "messages_es.properties"), app.resolve(base + "messages_fr.properties"));
        assertTrue(find(appDoctor(), "translations", Doctor.PROBLEM).contains("Messages.LANGUAGES"));
    }

    @Test
    public void theTemplatesNamesAndAZeroVersionAreFound() throws Exception {
        String p = new String(Files.readAllBytes(app.resolve("gradle.properties")), StandardCharsets.ISO_8859_1);
        write("gradle.properties", p.replace("app.id=com.acme.notes", "app.id=com.example.app")
                .replace("version=1.0.0", "version=0.1.0"));
        Doctor d = appDoctor();
        assertTrue(find(d, "app", Doctor.WARNING).contains("com.example.app"));
        assertTrue(find(d, "app", Doctor.PROBLEM).contains("version 0.1.0"));
    }

    @Test
    public void aMissingIconIsAProblem() throws Exception {
        Files.delete(app.resolve("brand/icon.png"));
        assertTrue(find(appDoctor(), "icon", Doctor.PROBLEM).contains("missing"));
    }

    @Test
    public void javaHomeBelow17IsAProblem() throws Exception {
        Path jdk = temp.newFolder("jdk8").toPath();
        Files.write(jdk.resolve("release"), "JAVA_VERSION=\"1.8.0_392\"\n".getBytes(StandardCharsets.ISO_8859_1));
        Map<String, String> env = new HashMap<String, String>();
        env.put("JAVA_HOME", jdk.toString());
        Doctor d = new Doctor("Mac OS X", env);
        d.environment();
        assertTrue(find(d, "java", Doctor.PROBLEM).contains("Java 8"));
    }

    @Test
    public void theReleaseFileGivesTheFeatureVersion() throws Exception {
        Path release = temp.newFile("release").toPath();
        Files.write(release, "IMPLEMENTOR=\"x\"\nJAVA_VERSION=\"21.0.5\"\n".getBytes(StandardCharsets.ISO_8859_1));
        assertEquals(21, Doctor.feature(release));
    }

    @Test
    public void outsideAnAppOnlyJavaAndToolsAreChecked() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Cimiento.run(new String[] {"doctor", "--dir", temp.getRoot().getPath(), "--json"}, new PrintStream(out), System.err);
        assertTrue(out.toString("UTF-8").contains("\"app\":false"));
    }
}
