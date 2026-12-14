package com.example.app.workbench;

import co.vimagox.abanico.app.Abanico;

/** The app's own components in all their variants, in each of its themes: {@code ./gradlew :workbench:run}. */
public final class Workbench {

    private Workbench() {
    }

    public static void main(String[] args) {
        Abanico.create()
                .title("My App components")
                .sourceRoot("src/main/java")
                .theme("Light", theme("light"))
                .theme("Dark", theme("dark"))
                .launch(args);
    }

    /** One of the app's themes, from the components' module. */
    private static String theme(String name) {
        return Workbench.class.getResource("/com/example/app/themes/" + name + ".css").toExternalForm();
    }
}
