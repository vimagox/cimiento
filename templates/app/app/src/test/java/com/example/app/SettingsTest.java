package com.example.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SettingsTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void noFileMeansTheDefaults() {
        Settings s = Settings.load(temp.getRoot().toPath().resolve("none"));
        assertTrue(s.get(Settings.SPLASH, true));
        assertEquals("", s.get(Settings.LANGUAGE, ""));
    }

    @Test
    public void whatIsSavedIsReadBack() {
        Path folder = temp.getRoot().toPath().resolve("app");
        Settings s = Settings.load(folder);
        s.set(Settings.SPLASH, false);
        s.set(Settings.LANGUAGE, "es");
        s.set(MainWindow.WIDTH, 800.5);
        s.save();

        Settings again = Settings.load(folder);
        assertFalse(again.get(Settings.SPLASH, true));
        assertEquals("es", again.get(Settings.LANGUAGE, ""));
        assertEquals(800.5, again.get(MainWindow.WIDTH, 0.0), 0);
    }

    @Test
    public void aNumberThatIsNotOneMeansTheDefault() throws Exception {
        Path folder = temp.getRoot().toPath();
        Files.write(folder.resolve("settings.properties"), "window.width=wide\n".getBytes(StandardCharsets.UTF_8));
        assertEquals(960, Settings.load(folder).get(MainWindow.WIDTH, 960.0), 0);
    }

    @Test
    public void theAppHomePropertyNamesTheFolder() {
        String before = System.getProperty("app.home");
        System.setProperty("app.home", temp.getRoot().getPath());
        try {
            assertEquals(temp.getRoot().toPath(), Settings.folder(new AppInfo("My App", "com.example.app", "1.0.0")));
        } finally {
            if (before == null) System.clearProperty("app.home");
            else System.setProperty("app.home", before);
        }
    }
}
