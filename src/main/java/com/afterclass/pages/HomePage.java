package com.afterclass.pages;

import com.afterclass.AcademicProgress;
import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;

public final class HomePage {

    private HomePage() {
    }

    public static Parent create() {
        VBox header = buildHeader();

        Button campaign = major(
                "Academic Adventure",
                "Explore lessons, complete quizzes, and take your year exam.",
                App::showCampaign
        );

        Button solo = major(
                "Solo",
                "Create your own quizzes or practice with saved questions.",
                App::showSolo
        );

        Button pvp = major(
                "PvP",
                "Challenge other players or join a game using a lobby code.",
                App::showPvp
        );

        VBox modes = new VBox(7, campaign, solo, pvp);
        modes.getStyleClass().add("dashboard-mode-list");

        Label exploreTitle = new Label("EXPLORE");
        exploreTitle.getStyleClass().add("dashboard-section-title");

        Button shop = minor("Shop", "Spend your coins", App::showShop);
        Button customize = minor("Customize", "Personalize your character", App::showCustomizer);
        Button history = minor("History", "Review your past games", App::showHistory);

        HBox secondary = new HBox(8, shop, customize, history);
        secondary.setAlignment(Pos.CENTER_LEFT);
        secondary.getStyleClass().add("dashboard-secondary");

        for (Button button : new Button[]{shop, customize, history}) {
            HBox.setHgrow(button, Priority.ALWAYS);
        }

        VBox exploreBlock = new VBox(7, exploreTitle, secondary);
        exploreBlock.getStyleClass().add("dashboard-explore-block");

        VBox body = new VBox(header, modes, exploreBlock);
        body.getStyleClass().add("dashboard-content");
        body.setFillWidth(true);

        return SceneFrame.homeHub(body);
    }

    private static VBox buildHeader() {
        Label welcome = new Label("Welcome Back!");
        welcome.getStyleClass().add("dashboard-welcome");

        Label subtitle = new Label("Your next adventure starts here.");
        subtitle.getStyleClass().add("dashboard-welcome-sub");
        subtitle.setWrapText(true);

        VBox welcomeLines = new VBox(2, welcome, subtitle);
        welcomeLines.getStyleClass().add("dashboard-welcome-lines");

        Label levelValue = new Label("Level 1");
        levelValue.getStyleClass().add("dashboard-level-value");

        Label xpLabel = new Label("0 / 100 XP");
        xpLabel.getStyleClass().add("dashboard-xp-text");

        ProgressBar xpBar = new ProgressBar(0);
        xpBar.setMaxWidth(Double.MAX_VALUE);
        xpBar.getStyleClass().add("dashboard-xp-bar");

        bindProgress(levelValue, xpBar, xpLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox levelRow = new HBox(10, levelValue, spacer, xpLabel);
        levelRow.setAlignment(Pos.CENTER_LEFT);
        levelRow.setMaxWidth(Double.MAX_VALUE);

        VBox progress = new VBox(5, levelRow, xpBar);
        progress.getStyleClass().add("dashboard-progress-card");
        progress.setMaxWidth(Double.MAX_VALUE);

        VBox header = new VBox(welcomeLines, progress);
        header.getStyleClass().add("dashboard-header-block");
        header.setSpacing(8);
        VBox.setMargin(progress, new Insets(2, 0, 0, 0));
        header.setMaxWidth(Double.MAX_VALUE);
        return header;
    }

    private static void bindProgress(Label levelValue, ProgressBar xpBar, Label xpLabel) {
        User user = User.current();
        if (user == null) {
            levelValue.setText("Level 1");
            xpLabel.setText("Sign in to track XP");
            setXpProgress(xpBar, 0);
            return;
        }
        try {
            int xp = AcademicProgress.xp(user.getId());
            int level = 1 + xp / 100;
            int intoLevel = xp % 100;
            levelValue.setText("Level " + level);
            xpLabel.setText(intoLevel + " / 100 XP");
            setXpProgress(xpBar, Math.min(1.0, Math.max(0, intoLevel / 100.0)));
        } catch (SQLException ex) {
            levelValue.setText("Level —");
            xpLabel.setText(Database.explain(ex));
            setXpProgress(xpBar, 0);
        }
    }

    private static void setXpProgress(ProgressBar xpBar, double target) {
        double start = xpBar.getProgress();
        if (Math.abs(start - target) < 0.001) {
            xpBar.setProgress(target);
            return;
        }
        Timeline timeline = new Timeline(
                new KeyFrame(
                        Duration.millis(480),
                        new KeyValue(xpBar.progressProperty(), target, Interpolator.EASE_BOTH)));
        timeline.play();
    }

    private static Button major(String title, String detail, Runnable action) {
        Label name = new Label(title);
        name.getStyleClass().add("mode-card-title");
        name.setWrapText(true);

        Label description = new Label(detail);
        description.getStyleClass().add("mode-card-description");
        description.setWrapText(true);

        VBox content = new VBox(2, name, description);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().addAll("mode-card", "mode-card-dashboard");
        button.setOnAction(e -> action.run());

        return button;
    }

    private static Button minor(String title, String detail, Runnable action) {
        Label name = new Label(title);
        name.getStyleClass().add("secondary-card-title");
        name.setWrapText(true);

        Label description = new Label(detail);
        description.getStyleClass().add("secondary-card-description");
        description.setWrapText(true);

        VBox content = new VBox(2, name, description);
        content.setAlignment(Pos.CENTER_LEFT);

        Button button = new Button();
        button.setGraphic(content);
        button.setMaxWidth(Double.MAX_VALUE);
        button.getStyleClass().addAll("secondary-card", "secondary-card-dashboard");
        button.setOnAction(e -> action.run());

        return button;
    }
}