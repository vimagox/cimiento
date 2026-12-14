package com.example.app.components;

import javafx.beans.property.StringProperty;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * What a view shows when it has nothing yet: a title, and a line that says what to do. Without the line, the title
 * alone. An example of the app's own components: replace it, or keep it and add yours beside it.
 */
public final class EmptyState extends VBox {

    private final Label title = new Label();
    private final Label detail = new Label();

    public EmptyState() {
        getStyleClass().add("empty-state");
        getStylesheets().add(EmptyState.class.getResource("empty-state.css").toExternalForm());
        title.getStyleClass().add("empty-state-title");
        detail.getStyleClass().add("empty-state-detail");
        detail.setWrapText(true);
        // no line, no space for it
        detail.managedProperty().bind(detail.textProperty().isNotEmpty());
        detail.visibleProperty().bind(detail.managedProperty());
        getChildren().addAll(title, detail);
    }

    public EmptyState(String title, String detail) {
        this();
        setTitle(title);
        setDetail(detail);
    }

    /** The title's label, to give it an id a recorded step can name. */
    public Label titleLabel() {
        return title;
    }

    public StringProperty titleProperty() {
        return title.textProperty();
    }

    public String getTitle() {
        return title.getText();
    }

    public void setTitle(String value) {
        title.setText(value);
    }

    public StringProperty detailProperty() {
        return detail.textProperty();
    }

    public String getDetail() {
        return detail.getText();
    }

    public void setDetail(String value) {
        detail.setText(value);
    }
}
