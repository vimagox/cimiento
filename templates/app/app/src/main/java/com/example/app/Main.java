package com.example.app;

import javafx.application.Application;

/** Starts the app: with the splash screen unless the settings turn it off. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        Settings settings = Settings.load(Settings.folder(AppInfo.load()));
        if (settings.get(Settings.SPLASH, true)) System.setProperty("javafx.preloader", Splash.class.getName());
        Application.launch(App.class, args);
    }
}
