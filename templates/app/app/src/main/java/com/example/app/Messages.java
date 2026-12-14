package com.example.app;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import co.vimagox.ladrillo.Words;

/** The app's words, from the messages bundles beside this class, in one language. */
public final class Messages {

    /** The languages the app has words for, as language tags; English is the base bundle. */
    public static final List<String> LANGUAGES = List.of("en", "es");

    private final Locale locale;
    private final ResourceBundle bundle;

    public Messages(Locale locale) {
        this.locale = locale;
        this.bundle = bundle(locale);
    }

    /** The app's words in {@code locale}; the base bundle is English, never the system's language instead. */
    static ResourceBundle bundle(Locale locale) {
        return ResourceBundle.getBundle("com.example.app.messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
    }

    /**
     * Ladrillo's components write their few words (a check's message, a search prompt) in this language, and a key in
     * the app's messages beats Ladrillo's own: its keys are in Ladrillo's words.properties.
     */
    public Messages shareWithLadrillo() {
        Words.setLocale(locale);
        Words.addBundle(Messages::bundle);
        return this;
    }

    /** The words in the language the settings name, else the system's. */
    public static Messages of(Settings settings) {
        String tag = settings.get(Settings.LANGUAGE, "");
        return new Messages(tag.isEmpty() ? Locale.getDefault() : Locale.forLanguageTag(tag));
    }

    public Locale locale() {
        return locale;
    }

    /** The words for {@code key}, with {@code args} put in their places ({0}, {1}...). */
    public String get(String key, Object... args) {
        String text;
        try {
            text = bundle.getString(key);
        } catch (MissingResourceException e) {
            return "!" + key + "!";
        }
        return args.length == 0 ? text : new MessageFormat(text, locale).format(args);
    }
}
