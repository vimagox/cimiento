package com.example.app;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import co.vimagox.huella.Player;
import co.vimagox.huella.format.ScriptFormat;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

/** Huella in the app: off until the settings turn it on, and its scripts play in the main window. */
public class RecordingTest {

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
        if (app != null) {
            FxToolkit.setupFixture(stage::hide);
            FxToolkit.cleanupApplication(app);
        }
        System.clearProperty("app.home");
    }

    @Test
    public void theBarAndTheToolsAreOffUntilTheSettingsTurnThemOn() throws Exception {
        Settings settings = Settings.load(home.getRoot().toPath());
        Recording[] recording = new Recording[1];
        FxToolkit.setupFixture(() -> {
            stage.setScene(new Scene(new Pane(), 200, 100));
            stage.show();
            recording[0] = new Recording(stage);
            recording[0].apply(settings);
        });
        assertFalse(recording[0].barOn());
        assertFalse(recording[0].toolsOn());

        settings.set(Settings.RECORDING_BAR, true);
        settings.set(Settings.RECORDING_TOOLS, true);
        FxToolkit.setupFixture(() -> recording[0].apply(settings));
        assertTrue(recording[0].barOn());
        assertTrue(recording[0].toolsOn());

        settings.set(Settings.RECORDING_BAR, false);
        settings.set(Settings.RECORDING_TOOLS, false);
        FxToolkit.setupFixture(() -> recording[0].apply(settings));
        assertFalse(recording[0].barOn());
        assertFalse(recording[0].toolsOn());
    }

    @Test
    public void aScriptPlaysInTheMainWindow() throws Exception {
        Settings settings = Settings.load(home.getRoot().toPath());
        settings.set(Settings.LANGUAGE, "en");
        settings.save();
        app = FxToolkit.setupApplication(App.class);
        WaitForAsyncUtils.waitForFxEvents();
        Player.play(ScriptFormat.read(RecordingTest.class, "main-window.huella"), stage).assertPassed();
    }
}
