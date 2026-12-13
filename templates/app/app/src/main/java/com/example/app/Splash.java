package com.example.app;

import javafx.application.Preloader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

/** The splash screen: the app's icon, name and version, and the progress App.init reports, until the main window. */
public class Splash extends Preloader {

    private Stage stage;
    private final ProgressBar progress = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);

    @Override
    public void start(Stage stage) {
        this.stage = stage;
        AppInfo info = AppInfo.load();

        Label name = new Label(info.name());
        name.getStyleClass().add("splash-name");
        Label version = new Label(info.version());
        version.getStyleClass().add("splash-version");
        progress.setPrefWidth(240);

        VBox box = new VBox(12);
        Image icon = Icons.sized(128);
        if (icon != null) box.getChildren().add(new ImageView(icon));
        box.getChildren().addAll(name, version, progress);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(32, 48, 32, 48));
        box.getStyleClass().add("splash");

        Scene scene = new Scene(box);
        scene.getStylesheets().add(Splash.class.getResource("app.css").toExternalForm());
        stage.initStyle(StageStyle.UNDECORATED);
        stage.getIcons().setAll(Icons.all());
        stage.setTitle(info.name());
        stage.setScene(scene);
        stage.centerOnScreen();
        stage.show();
    }

    @Override
    public void handleApplicationNotification(PreloaderNotification note) {
        if (note instanceof ProgressNotification p) progress.setProgress(p.getProgress());
    }

    @Override
    public void handleStateChangeNotification(StateChangeNotification note) {
        // the main window is about to show
        if (note.getType() == StateChangeNotification.Type.BEFORE_START) stage.hide();
    }
}
