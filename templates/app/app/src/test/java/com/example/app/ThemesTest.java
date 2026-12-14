package com.example.app;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import java.util.List;
import javafx.application.Application;
import javafx.stage.Stage;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.testfx.api.FxToolkit;
import org.testfx.util.WaitForAsyncUtils;

/** The app opens in the theme the settings name, and a new theme reaches every open window at once. */
public class ThemesTest {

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

    private static String last(List<String> sheets) {
        return sheets.get(sheets.size() - 1);
    }

    @Test
    public void everyThemeHasItsStylesheet() {
        for (String theme : Themes.THEMES) assertNotNull(theme, Themes.class.getResource("themes/" + theme + ".css"));
    }

    @Test
    public void anUnknownThemeIsLight() {
        Settings settings = Settings.load(home.getRoot().toPath());
        assertEquals(Themes.LIGHT, Themes.of(settings));
        settings.set(Settings.THEME, "neon");
        assertEquals(Themes.LIGHT, Themes.of(settings));
    }

    @Test
    public void theAppOpensInItsThemeAndSwitchesAtOnce() throws Exception {
        Settings settings = Settings.load(home.getRoot().toPath());
        settings.set(Settings.THEME, Themes.DARK);
        settings.save();

        app = FxToolkit.setupApplication(App.class);
        WaitForAsyncUtils.waitForFxEvents();
        assertThat(last(stage.getScene().getStylesheets()), endsWith("themes/dark.css"));

        FxToolkit.setupFixture(() -> Themes.applyToAll(Themes.LIGHT));
        assertThat(last(stage.getScene().getStylesheets()), endsWith("themes/light.css"));
    }
}
