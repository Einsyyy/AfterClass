package com.afterclass.pages;

import com.afterclass.App;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/** About AfterClass — opened from the post-login navigation bar. */
public final class AboutPage {

    private AboutPage() {
    }

    public static Parent create() {
        Label title = new Label("A LITTLE ABOUT AFTERCLASS");
        title.getStyleClass().add("dashboard-section-title");

        Label body = new Label(
                "AfterClass brings learning and gaming together. "
                        + "Explore academic challenges, build your knowledge, customize your character, "
                        + "and enjoy the journey beyond the classroom."
        );
        body.setWrapText(true);
        body.getStyleClass().add("dashboard-about-description");

        Label teamTitle = new Label("OUR TEAM");
        teamTitle.getStyleClass().add("dashboard-section-title");

        Label teamBody = new Label(
                "Park, Chang Hyun A.  •  Tolentino, Angela D.  •  Tampus, Jevric L."
        );
        teamBody.setWrapText(true);
        teamBody.getStyleClass().add("dashboard-about-description");

        Button back = new Button("BACK");
        back.getStyleClass().addAll("btn-secondary", "landing-about-back");
        back.setOnAction(e -> App.showPostLoginLanding());

        VBox content = new VBox(12, title, body, teamTitle, teamBody, back);
        content.setAlignment(Pos.TOP_LEFT);
        content.setPadding(new Insets(32, 40, 40, 40));
        content.getStyleClass().add("landing-about-panel");
        content.setMaxWidth(640);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("landing-about-scroll");
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        VBox root = new VBox(scroll);
        root.setAlignment(Pos.CENTER);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return root;
    }
}