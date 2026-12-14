package com.example.app;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.TreeSet;
import co.vimagox.ladrillo.Words;
import org.junit.After;
import org.junit.Test;

/** Every language has every key, none empty, each a pattern MessageFormat reads. */
public class MessagesTest {

    private static Properties bundle(String tag) throws IOException {
        String name = tag.equals("en") ? "messages.properties" : "messages_" + tag.replace('-', '_') + ".properties";
        Properties p = new Properties();
        try (InputStream in = Messages.class.getResourceAsStream(name)) {
            if (in == null) throw new AssertionError("No " + name + " for the language " + tag);
            try (Reader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                p.load(r);
            }
        }
        return p;
    }

    @Test
    public void everyLanguageHasEveryKey() throws IOException {
        Properties english = bundle("en");
        List<String> problems = new ArrayList<>();
        for (String tag : Messages.LANGUAGES) {
            Properties words = bundle(tag);
            for (String key : new TreeSet<>(english.stringPropertyNames())) {
                String text = words.getProperty(key);
                if (text == null || text.isBlank()) problems.add(tag + ": no words for " + key);
                else {
                    try {
                        new MessageFormat(text, Locale.forLanguageTag(tag));
                    } catch (IllegalArgumentException e) {
                        problems.add(tag + ": " + key + " is not a pattern: " + e.getMessage());
                    }
                }
            }
            for (String key : words.stringPropertyNames()) {
                if (!english.containsKey(key)) problems.add(tag + ": " + key + " is not in English");
            }
        }
        assertThat(problems, empty());
    }

    @Test
    public void wordsComeInTheLanguageAskedFor() {
        assertEquals("Ajustes", new Messages(Locale.forLanguageTag("es")).get("settings.title"));
        assertEquals("Settings", new Messages(Locale.forLanguageTag("en")).get("settings.title"));
    }

    @Test
    public void aLanguageWithoutWordsFallsBackToEnglish() {
        assertEquals("Settings", new Messages(Locale.JAPANESE).get("settings.title"));
    }

    @Test
    public void argumentsGoInTheirPlaces() {
        assertEquals("About My App", new Messages(Locale.ENGLISH).get("menu.help.about", "My App"));
    }

    @Test
    public void aMissingKeyShows() {
        assertEquals("!no.such.key!", new Messages(Locale.ENGLISH).get("no.such.key"));
    }

    @After
    public void forgetLadrillosWords() {
        Words.reset();
    }

    @Test
    public void ladrilloWritesInTheAppsLanguageAndReadsTheAppsWordsFirst() {
        new Messages(Locale.forLanguageTag("es")).shareWithLadrillo();
        assertEquals(Locale.forLanguageTag("es"), Words.getLocale());
        assertEquals("Buscar", Words.get("search.prompt"));     // Ladrillo's own Spanish
        assertEquals("Tema", Words.get("settings.theme"));      // the app's words, through Ladrillo
    }
}
