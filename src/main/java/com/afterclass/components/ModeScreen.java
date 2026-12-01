package com.afterclass.components;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/** Card menu used by Solo and PvP hubs. */
public final class ModeScreen {

    private ModeScreen() {
    }

    public static Parent pvpHub(Button... cards) {
        Label subtitle = new Label("Host a classroom quiz battle or join with a six-character room code.");
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("pvp-muted");
        subtitle.setMaxWidth(Double.MAX_VALUE);

        VBox list = new VBox(14);
        list.getStyleClass().add("pvp-landing-options");
        list.getChildren().addAll(cards);
        for (Button card : cards) {
            card.setMaxWidth(Double.MAX_VALUE);
        }
        VBox inner = new VBox(12, subtitle, list);
        inner.getStyleClass().add("pvp-panel-body");
        inner.setFillWidth(true);
        return SceneFrame.pvpDashboardHubCompact("PvP", inner);
    }

    public static Button pvpLandingCard(String title, String detail, String icon, Runnable action) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("pvp-landing-icon");

        Label name = new Label(title);
        name.getStyleClass().add("pvp-landing-title");

        Label body = new Label(detail);
        body.setWrapText(true);
        body.setMaxWidth(360);
        body.getStyleClass().add("pvp-landing-detail");

        VBox textCol = new VBox(5, name, body);
        textCol.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(textCol, Priority.ALWAYS);

        StackPane iconWrap = new StackPane(iconLabel);
        iconWrap.getStyleClass().add("pvp-landing-icon-wrap");
        iconWrap.setMinSize(52, 52);
        iconWrap.setPrefSize(52, 52);

        HBox row = new HBox(14, iconWrap, textCol);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setFillHeight(true);

        Button button = new Button();
        button.setGraphic(row);
        button.getStyleClass().add("pvp-landing-card");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setMinHeight(88);
        button.setPrefHeight(88);
        button.setOnAction(e -> action.run());
        return button;
    }

    public static Button pvpOption(String title, Runnable action) {
        Label name = new Label(title);
        name.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 20));
        name.setStyle("-fx-text-fill: #FBF3E4;");

        Button button = new Button();
        button.setGraphic(name);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(76);
        button.setStyle(cardStyle(false));
        button.setOnMouseEntered(e -> button.setStyle(cardStyle(true)));
        button.setOnMouseExited(e -> button.setStyle(cardStyle(false)));
        button.setOnAction(e -> action.run());
        return button;
    }

    public static Parent hub(String title, String subtitle, Node extra, Button... cards) {
        Label heading = new Label(title);
        heading.setWrapText(true);
        heading.setStyle("-fx-text-fill: #3A2A22; -fx-font-size: 22px; -fx-font-weight: bold;");

        Label blurb = new Label(subtitle);
        blurb.setWrapText(true);
        blurb.setStyle("-fx-text-fill: #3A2A22; -fx-font-size: 13px;");

        VBox list = new VBox(12);
        list.getChildren().addAll(cards);
        for (Button card : cards) {
            card.setMaxWidth(Double.MAX_VALUE);
        }

        VBox inner = new VBox(10, heading, blurb);
        inner.setAlignment(Pos.TOP_LEFT);
        if (extra != null) {
            inner.getChildren().add(extra);
        }
        inner.getChildren().add(list);
        inner.setFillWidth(true);
        return SceneFrame.hub(title, inner);
    }

    public static Button card(String title, String detail, Runnable action) {
        Label name = new Label(title);
        name.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 18));
        name.setStyle("-fx-text-fill: #FBF3E4;");

        Label body = new Label(detail);
        body.setWrapText(true);
        body.setFont(Font.font("Arial", 13));
        body.setStyle("-fx-text-fill: #E7D6BD;");

        VBox text = new VBox(6, name, body);
        text.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setPrefHeight(96);
        button.setStyle(cardStyle(false));
        button.setOnMouseEntered(e -> button.setStyle(cardStyle(true)));
        button.setOnMouseExited(e -> button.setStyle(cardStyle(false)));
        button.setOnAction(e -> action.run());
        return button;
    }

    private static String cardStyle(boolean hover) {
        return "-fx-background-color: " + (hover ? "#8C2436" : "#751C2B") + ";"
                + "-fx-background-radius: 16;"
                + "-fx-border-color: " + (hover ? "#FBF3E4" : "#3A2A22") + ";"
                + "-fx-border-radius: 16;"
                + "-fx-border-width: 3;"
                + "-fx-cursor: hand;"
                + "-fx-padding: 16;"
                + "-fx-alignment: top-left;";
    }
}
