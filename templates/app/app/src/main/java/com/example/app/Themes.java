package com.example.app;

import java.util.ArrayList;
import java.util.List;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Window;

/**
 * The app's themes: a stylesheet each in {@code themes/}, which sets Modena's looked-up colours, so the app's own
 * components and Ladrillo's follow. A new theme is a file there and a name here.
 */
public final class Themes {

    public static final String LIGHT = "light";
    public static final String DARK = "dark";
    /** The themes the settings page offers, in its order. */
    public static final List<String> THEMES = List.of(LIGHT, DARK);

    private Themes() {
    }

    /** The theme the settings name, or light. */
    public static String of(Settings settings) {
        String theme = settings.get(Settings.THEME, LIGHT);
        return THEMES.contains(theme) ? theme : LIGHT;
    }

    /** The stylesheets of a window in {@code theme}: the app's, then the theme's. */
    public static List<String> stylesheets(String theme) {
        List<String> sheets = new ArrayList<>();
        sheets.add(Themes.class.getResource("app.css").toExternalForm());
        sheets.add(Themes.class.getResource("themes/" + theme + ".css").toExternalForm());
        return sheets;
    }

    public static void apply(Scene scene, String theme) {
        scene.getStylesheets().setAll(stylesheets(theme));
    }

    public static void apply(Parent root, String theme) {
        root.getStylesheets().setAll(stylesheets(theme));
    }

    /** Every open window in {@code theme}, at once. */
    public static void applyToAll(String theme) {
        for (Window window : Window.getWindows()) {
            if (window.getScene() != null) apply(window.getScene(), theme);
        }
    }
}
