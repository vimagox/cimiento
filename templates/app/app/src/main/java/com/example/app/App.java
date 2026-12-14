package com.example.app;

import javafx.application.Application;
import javafx.application.Preloader.ProgressNotification;
import javafx.stage.Stage;

/** The app: reads its settings and words, shows the main window, and saves the settings when it closes. */
public class App extends Application {

    private AppInfo info;
    private Settings settings;
    private Messages words;

    @Override
    public void init() {
        // Off the JavaFX thread, while the splash screen shows: the place for slow work at start.
        info = AppInfo.load();
        notifyPreloader(new ProgressNotification(0.3));
        settings = Settings.load(Settings.folder(info));
        notifyPreloader(new ProgressNotification(0.6));
        words = Messages.of(settings).shareWithLadrillo();
        notifyPreloader(new ProgressNotification(1.0));
    }

    @Override
    public void start(Stage stage) {
        new MainWindow(info, settings, words).show(stage);
    }

    @Override
    public void stop() {
        settings.save();
    }
}
