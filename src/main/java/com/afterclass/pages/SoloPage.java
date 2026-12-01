package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** Solo mode hub — create or manage quizzes (no character column). */
public final class SoloPage {

    private SoloPage() {
    }

    public static Parent create() {
        Label title = new Label("Solo Mode");
        title.getStyleClass().add("solo-page-title");

        Label subtitle = new Label(
                "Create your own multiple-choice quizzes and practice whenever you like.");
        subtitle.getStyleClass().add("solo-page-subtitle");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(Double.MAX_VALUE);

        Button myQuizzes = navCard(
                "📋",
                "My Quizzes",
                "View, play, edit, and delete your saved quizzes.",
                App::showSoloList
        );
        Button createQuiz = navCard(
                "✎",
                "Create Quiz",
                "Build a quiz with questions, four choices, and optional images.",
                App::showSoloCreate
        );

        VBox cards = new VBox(14, myQuizzes, createQuiz);
        cards.setFillWidth(true);

        VBox body = new VBox(14, title, subtitle, cards);
        body.getStyleClass().addAll("solo-page", "dashboard-content-fit");
        body.setFillWidth(true);
        body.setMaxWidth(Double.MAX_VALUE);

        return SceneFrame.dashboardHubCompact("Solo", body);
    }

    private static Button navCard(String icon, String heading, String detail, Runnable action) {
        Label iconLabel = new Label(icon);
        iconLabel.getStyleClass().add("solo-nav-icon");

        Label name = new Label(heading);
        name.getStyleClass().add("solo-nav-card-title");

        Label desc = new Label(detail);
        desc.getStyleClass().add("solo-nav-card-desc");
        desc.setWrapText(true);
        desc.setMaxWidth(460);

        VBox text = new VBox(6, name, desc);
        text.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(text, Priority.ALWAYS);

        HBox graphic = new HBox(16, iconLabel, text);
        graphic.setAlignment(Pos.CENTER_LEFT);
        graphic.setMaxWidth(Double.MAX_VALUE);

        Button button = new Button();
        button.setGraphic(graphic);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().add("solo-nav-card");
        button.setOnAction(e -> action.run());
        return button;
    }
}