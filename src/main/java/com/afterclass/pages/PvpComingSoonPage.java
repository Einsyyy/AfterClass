package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.UiTheme;
import com.afterclass.components.SceneFrame;

import javafx.animation.FadeTransition;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Temporary PvP entry screen while multiplayer is held back for the demo. */
public final class PvpComingSoonPage {

    private PvpComingSoonPage() {
    }

    public static Parent create() {
        Label icon = new Label("✨");
        icon.getStyleClass().add("pvp-coming-soon-icon");

        Label heading = new Label("COMING SOON!");
        heading.getStyleClass().add("pvp-coming-soon-title");
        heading.setWrapText(true);
        heading.setMaxWidth(Double.MAX_VALUE);
        heading.setAlignment(Pos.CENTER);

        Label subtitle = new Label("Something exciting is coming. Stay tuned!");
        subtitle.getStyleClass().add("pvp-coming-soon-subtitle");
        subtitle.setWrapText(true);
        subtitle.setAlignment(Pos.CENTER);
        subtitle.setMaxWidth(420);

        Button dashboard = UiTheme.primaryButton("Back to Dashboard");
        dashboard.setPrefWidth(220);
        dashboard.setMinHeight(44);
        dashboard.setOnAction(e -> App.showDashboard());

        VBox announcement = new VBox(18, icon, heading, subtitle, dashboard);
        announcement.getStyleClass().add("pvp-coming-soon-stack");
        announcement.setAlignment(Pos.CENTER);
        announcement.setFillWidth(true);
        announcement.setMaxWidth(480);

        VBox card = new VBox(announcement);
        card.getStyleClass().addAll("scene-hub-panel-card", "pvp-coming-soon-card");
        card.setAlignment(Pos.CENTER);
        card.setMaxWidth(520);

        StackPane stage = new StackPane(card);
        stage.getStyleClass().add("pvp-coming-soon-stage");
        stage.setAlignment(Pos.CENTER);

        fadeIn(announcement);
        return SceneFrame.pvpCenterStage(stage);
    }

    private static void fadeIn(Parent node) {
        node.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(280), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }
}