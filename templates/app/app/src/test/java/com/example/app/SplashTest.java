package com.example.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import javafx.application.Preloader.ProgressNotification;
import javafx.application.Preloader.StateChangeNotification;
import javafx.scene.control.ProgressBar;
import javafx.stage.Stage;
import org.junit.Before;
import org.junit.Test;
import org.testfx.api.FxToolkit;

/** The splash screen shows the app's progress and goes when the main window comes. */
public class SplashTest {

    private Stage stage;
    private Splash splash;

    @Before
    public void show() throws Exception {
        FxToolkit.registerPrimaryStage();
        splash = new Splash();
        stage = FxToolkit.setupFixture(() -> {
            Stage s = new Stage();
            splash.start(s);
            return s;
        });
    }

    @Test
    public void itShowsTheProgressTheAppReports() throws Exception {
        assertTrue(stage.isShowing());
        FxToolkit.setupFixture(() -> splash.handleApplicationNotification(new ProgressNotification(0.5)));
        ProgressBar bar = (ProgressBar) stage.getScene().lookup(".progress-bar");
        assertEquals(0.5, bar.getProgress(), 0);
    }

    @Test
    public void itGoesWhenTheMainWindowComes() throws Exception {
        FxToolkit.setupFixture(() -> splash.handleStateChangeNotification(
                new StateChangeNotification(StateChangeNotification.Type.BEFORE_START)));
        assertFalse(stage.isShowing());
    }
}
