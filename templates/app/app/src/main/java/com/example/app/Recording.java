package com.example.app;

import java.io.IOException;
import co.vimagox.huella.control.Control;
import co.vimagox.huella.ui.RecordingBar;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

/**
 * Huella in the app: what the person does, as steps they can read, save and play back, kept on this machine. The
 * recording bar (on {@link #SHORTCUT}) and the control for local tools are each behind a setting, off until the
 * person turns them on.
 */
public final class Recording {

    /** Opens and closes the recording bar. */
    public static final KeyCombination SHORTCUT = KeyCombination.keyCombination("Shortcut+Shift+R");

    private final Stage stage;
    private Runnable shortcut;
    private Control control;

    public Recording(Stage stage) {
        this.stage = stage;
    }

    /** Turns the bar's shortcut and the control on or off, as the settings say. */
    public void apply(Settings settings) {
        boolean bar = settings.get(Settings.RECORDING_BAR, false);
        if (bar && shortcut == null) {
            shortcut = RecordingBar.installShortcut(stage, SHORTCUT);
        } else if (!bar && shortcut != null) {
            shortcut.run();
            shortcut = null;
        }
        boolean tools = settings.get(Settings.RECORDING_TOOLS, false);
        if (tools && control == null) {
            try {
                control = Control.start(stage);
            } catch (IOException e) {
                System.err.println("Tools cannot reach the app: " + e);
            }
        } else if (!tools && control != null) {
            control.close();
            control = null;
        }
    }

    public boolean barOn() {
        return shortcut != null;
    }

    public boolean toolsOn() {
        return control != null;
    }

    /** Closes the control, when the app stops. */
    public void close() {
        if (control != null) control.close();
        control = null;
    }
}
