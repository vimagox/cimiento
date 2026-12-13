package com.example.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import javafx.application.Application;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

/** The app as a person starts it: its main window opens, and the app remembers where the window was. */
public class AppTest {

    @Rule
    public final TemporaryFolder home = new TemporaryFolder();

    private Stage stage;
    private Application app;

    @Before
    public void folder() throws Exception {
        System.setProperty("app.home", home.getRoot().getPath());
        stage = FxToolkit.registerPrimaryStage();
    }

    @After
    public void close() throws Exception {
        if (app != null) quit();
        System.clearProperty("app.home");
    }

    private void start() throws Exception {
        app = FxToolkit.setupApplication(App.class);
        WaitForAsyncUtils.waitForFxEvents();
    }

    /** As the Quit menu does: the window closes, then the app stops. */
    private void quit() throws Exception {
        FxToolkit.setupFixture(stage::hide);
        FxToolkit.cleanupApplication(app);
        app = null;
    }

    @Test
    public void theMainWindowOpensWithTheAppsNameAndIcon() throws Exception {
        start();
        assertTrue(stage.isShowing());
        assertEquals(AppInfo.load().name(), stage.getTitle());
        assertFalse(stage.getIcons().isEmpty());
    }

    @Test
    public void theWindowOpensWhereItWasAndAsLargeAsItWas() throws Exception {
        start();
        FxToolkit.setupFixture(() -> {
            stage.setX(40);
            stage.setY(30);
            stage.setWidth(700);
            stage.setHeight(500);
        });
        double width = stage.getScene().getWidth();
        double height = stage.getScene().getHeight();
        quit();

        Path folder = home.getRoot().toPath();
        Settings saved = Settings.load(folder);
        assertEquals(40, saved.get(MainWindow.X, 0.0), 0);
        assertEquals(width, saved.get(MainWindow.WIDTH, 0.0), 0);

        start();
        assertEquals(40, stage.getX(), 0);
        assertEquals(30, stage.getY(), 0);
        assertEquals(width, stage.getScene().getWidth(), 0);
        assertEquals(height, stage.getScene().getHeight(), 0);
    }
}
