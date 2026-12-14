package com.example.app;

import java.util.Locale;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;
import javafx.util.StringConverter;
import co.vimagox.ladrillo.field.LadSegmentedControl;

/** The settings, on one page: changed when the person presses OK. */
public final class SettingsPage {

    private final AppInfo info;
    private final Settings settings;
    private final Messages words;

    public SettingsPage(AppInfo info, Settings settings, Messages words) {
        this.info = info;
        this.settings = settings;
        this.words = words;
    }

    public void showAndWait(Window owner) {
        ComboBox<String> language = new ComboBox<>();
        language.setId("language");
        language.getItems().add("");
        language.getItems().addAll(Messages.LANGUAGES);
        language.setConverter(new StringConverter<>() {
            @Override
            public String toString(String tag) {
                return tag == null || tag.isEmpty() ? words.get("settings.language.system") : nameOf(tag);
            }

            @Override
            public String fromString(String text) {
                throw new UnsupportedOperationException();
            }
        });
        language.setValue(settings.get(Settings.LANGUAGE, ""));
        Label languageLabel = new Label(words.get("settings.language"));
        languageLabel.setLabelFor(language);
        Label restart = new Label(words.get("settings.restart", info.name()));
        restart.setWrapText(true);
        restart.getStyleClass().add("settings-note");

        LadSegmentedControl<String> theme = LadSegmentedControl.of(Themes.of(settings), new StringConverter<>() {
            @Override
            public String toString(String name) {
                return name == null ? "" : words.get("settings.theme." + name);
            }

            @Override
            public String fromString(String text) {
                throw new UnsupportedOperationException();
            }
        }, Themes.THEMES);
        theme.setId("theme");
        Label themeLabel = new Label(words.get("settings.theme"));
        themeLabel.setLabelFor(theme);

        CheckBox splash = new CheckBox(words.get("settings.splash"));
        splash.setId("splash");
        splash.setSelected(settings.get(Settings.SPLASH, true));

        CheckBox bar = new CheckBox(words.get("settings.recording.bar", Recording.SHORTCUT.getDisplayText()));
        bar.setId("recording-bar");
        bar.setSelected(settings.get(Settings.RECORDING_BAR, false));
        CheckBox tools = new CheckBox(words.get("settings.recording.tools", info.name()));
        tools.setId("recording-tools");
        tools.setSelected(settings.get(Settings.RECORDING_TOOLS, false));

        GridPane grid = new GridPane();
        grid.getStyleClass().add("settings");
        grid.addRow(0, languageLabel, language);
        grid.add(restart, 1, 1);
        grid.addRow(2, themeLabel, theme);
        grid.add(splash, 0, 3, 2, 1);
        grid.add(bar, 0, 4, 2, 1);
        grid.add(tools, 0, 5, 2, 1);

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(words.get("settings.title"));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Themes.apply(dialog.getDialogPane(), Themes.of(settings));
        dialog.showAndWait().filter(b -> b == ButtonType.OK).ifPresent(b -> {
            settings.set(Settings.LANGUAGE, language.getValue());
            settings.set(Settings.SPLASH, splash.isSelected());
            settings.set(Settings.RECORDING_BAR, bar.isSelected());
            settings.set(Settings.RECORDING_TOOLS, tools.isSelected());
            // a theme shows at once, in every window
            settings.set(Settings.THEME, theme.getValue());
            Themes.applyToAll(theme.getValue());
            settings.save();
        });
    }

    /** A language's name in that language: English, Español. */
    static String nameOf(String tag) {
        Locale locale = Locale.forLanguageTag(tag);
        String name = locale.getDisplayName(locale);
        return name.isEmpty() ? tag : name.substring(0, 1).toUpperCase(locale) + name.substring(1);
    }
}
