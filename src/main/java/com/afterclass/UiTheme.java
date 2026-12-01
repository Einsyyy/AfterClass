
package com.afterclass;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;

/**
 * Shared AfterClass controls.
 * Visual styling is defined in afterclass.css.
 */
public final class UiTheme {

    public static final String MAROON = "#751C2B";
    public static final String CREAM = "#F7F0E6";
    public static final String PANEL = "#FFFFFF";
    public static final String TEXT = "#3A2A22";
    public static final String MUTED = "#78685D";
    public static final String BEIGE = "#E7D6BD";
    public static final String GOLD = "#C6A15B";

    private UiTheme() {
    }

    public static Label title(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("page-title");
        label.setWrapText(true);
        return label;
    }

    public static Label subtitle(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("page-subtitle");
        label.setWrapText(true);
        return label;
    }

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-primary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static Button secondaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("btn-secondary");
        button.setMaxWidth(Double.MAX_VALUE);
        return button;
    }

    public static Button compactButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("btn-primary", "btn-compact");
        return button;
    }

    public static void alert(String title, String message) {
        Alert alert = new Alert(
                Alert.AlertType.INFORMATION,
                message,
                ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void warn(String title, String message) {
        Alert alert = new Alert(
                Alert.AlertType.WARNING,
                message,
                ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    public static void error(String title, String message) {
        Alert alert = new Alert(
                Alert.AlertType.ERROR,
                message,
                ButtonType.OK
        );
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
