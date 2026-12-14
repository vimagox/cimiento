package com.example.app;

import com.example.app.components.EmptyState;

import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuBar;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.input.KeyCombination;
import javafx.scene.layout.BorderPane;
import javafx.stage.Screen;
import javafx.stage.Stage;

/** The main window: a menu and the app's content, in the place and at the size it had when it last closed. */
public final class MainWindow {

    static final String X = "window.x";
    static final String Y = "window.y";
    static final String WIDTH = "window.width";
    static final String HEIGHT = "window.height";
    static final String MAXIMIZED = "window.maximized";

    private final AppInfo info;
    private final Settings settings;
    private final Messages words;
    private Recording recording;

    public MainWindow(AppInfo info, Settings settings, Messages words) {
        this.info = info;
        this.settings = settings;
        this.words = words;
    }

    /** Huella's bar and control in this window, once it shows. */
    Recording recording() {
        return recording;
    }

    public void show(Stage stage) {
        EmptyState empty = new EmptyState(words.get("main.empty"), words.get("main.empty.detail"));
        empty.titleLabel().setId("main-empty");
        BorderPane root = new BorderPane(empty);
        root.setTop(menu(stage));
        root.getStyleClass().add("main");

        Scene scene = new Scene(root, settings.get(WIDTH, 960.0), settings.get(HEIGHT, 640.0));
        Themes.apply(scene, Themes.of(settings));
        stage.setScene(scene);
        stage.setTitle(info.name());
        stage.getIcons().setAll(Icons.all());
        place(stage);
        stage.setOnHidden(e -> {
            remember(stage);
            recording.close();
        });
        stage.show();
        recording = new Recording(stage);
        recording.apply(settings);
    }

    private MenuBar menu(Stage stage) {
        MenuItem settingsItem = new MenuItem(words.get("menu.file.settings"));
        settingsItem.setId("settings");
        settingsItem.setAccelerator(KeyCombination.keyCombination("Shortcut+Comma"));
        settingsItem.setOnAction(e -> {
            new SettingsPage(info, settings, words).showAndWait(stage);
            recording.apply(settings);
        });
        MenuItem quit = new MenuItem(words.get("menu.file.quit"));
        quit.setId("quit");
        quit.setAccelerator(KeyCombination.keyCombination("Shortcut+Q"));
        quit.setOnAction(e -> stage.close());
        Menu file = new Menu(words.get("menu.file"), null, settingsItem, new SeparatorMenuItem(), quit);

        MenuItem about = new MenuItem(words.get("menu.help.about", info.name()));
        about.setId("about");
        about.setOnAction(e -> about(stage));
        Menu help = new Menu(words.get("menu.help"), null, about);

        MenuBar bar = new MenuBar(file, help);
        bar.setUseSystemMenuBar(true);
        return bar;
    }

    private void about(Stage owner) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.initOwner(owner);
        alert.setTitle(words.get("about.title", info.name()));
        alert.setHeaderText(info.name());
        alert.setContentText(words.get("about.version", info.version()));
        alert.showAndWait();
    }

    /** Puts the window where it was, when that place is still on a screen; else it is centred. */
    private void place(Stage stage) {
        double x = settings.get(X, Double.NaN);
        double y = settings.get(Y, Double.NaN);
        if (!Double.isNaN(x) && !Double.isNaN(y)
                && !Screen.getScreensForRectangle(new Rectangle2D(x, y, stage.getScene().getWidth(), 40)).isEmpty()) {
            stage.setX(x);
            stage.setY(y);
        } else {
            stage.centerOnScreen();
        }
        stage.setMaximized(settings.get(MAXIMIZED, false));
    }

    private void remember(Stage stage) {
        settings.set(MAXIMIZED, stage.isMaximized());
        if (stage.isMaximized()) return;
        settings.set(X, stage.getX());
        settings.set(Y, stage.getY());
        settings.set(WIDTH, stage.getScene().getWidth());
        settings.set(HEIGHT, stage.getScene().getHeight());
    }
}
