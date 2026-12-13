package com.example.app;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

/** The app's name, id and version, as gradle.properties gives them to the build. */
public record AppInfo(String name, String id, String version) {

    /** Reads app.properties, which the build fills in. */
    public static AppInfo load() {
        Properties p = new Properties();
        try (InputStream in = AppInfo.class.getResourceAsStream("app.properties")) {
            if (in == null) throw new IllegalStateException("app.properties is missing: build the app with Gradle");
            p.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new AppInfo(p.getProperty("name"), p.getProperty("id"), p.getProperty("version"));
    }
}
