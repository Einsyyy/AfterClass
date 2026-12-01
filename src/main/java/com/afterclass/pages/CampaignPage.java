package com.afterclass.pages;

import java.sql.SQLException;
import java.util.Map;

import com.afterclass.AcademicCatalog;
import com.afterclass.AcademicProgress;
import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.PlayerSession;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

public final class CampaignPage {

    private CampaignPage() {
    }

    public static Parent create() {

        User user = User.current();

        if (user == null) {
            UiTheme.warn("Academic Adventure", "Log in first.");
            return HomePage.create();
        }

        String name = user.getUsername();

        Label eyebrow = new Label("YOUR LEARNING JOURNEY");
        eyebrow.getStyleClass().add("dashboard-eyebrow");

        Label heading = new Label("Academic Adventure");
        heading.getStyleClass().add("dashboard-heading");
        heading.setWrapText(true);

        Label subtitle = new Label(
                name + "  ·  " + AcademicCatalog.YEAR
                + "  ·  " + AcademicCatalog.SEMESTER
        );
        subtitle.getStyleClass().add("dashboard-description");
        subtitle.setWrapText(true);

        // Level card
        Label levelCaption = new Label("CURRENT LEVEL");
        levelCaption.getStyleClass().add("stat-caption");

        Label levelLabel = new Label("Loading...");
        levelLabel.getStyleClass().add("stat-value");

        ProgressBar xpBar = new ProgressBar(0);
        xpBar.setMaxWidth(Double.MAX_VALUE);
        xpBar.getStyleClass().add("progress-xp");

        Label xpLabel = new Label("Loading experience...");
        xpLabel.getStyleClass().add("stat-description");

        VBox levelCard = new VBox(9, levelCaption, levelLabel, xpBar, xpLabel);
        levelCard.getStyleClass().add("academic-stat-card");
        levelCard.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(levelCard, Priority.ALWAYS);

        // Coins card
        Label coinCaption = new Label("YOUR COINS");
        coinCaption.getStyleClass().add("stat-caption");

        Label coinLabel = new Label(String.valueOf(PlayerSession.points()));
        coinLabel.getStyleClass().add("stat-value");

        Label coinDescription = new Label("Available to spend in the shop");
        coinDescription.getStyleClass().add("stat-description");
        coinDescription.setWrapText(true);

        VBox coinCard = new VBox(9, coinCaption, coinLabel, coinDescription);
        coinCard.getStyleClass().add("academic-stat-card");
        coinCard.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(coinCard, Priority.ALWAYS);

        HBox stats = new HBox(12, levelCard, coinCard);
        stats.setAlignment(Pos.CENTER);

        // Lesson progress
        Label progressCaption = new Label("LESSON PROGRESS");
        progressCaption.getStyleClass().add("stat-caption");

        Label progressLabel = new Label("Loading lessons...");
        progressLabel.getStyleClass().add("progress-heading");

        ProgressBar lessonBar = new ProgressBar(0);
        lessonBar.setMaxWidth(Double.MAX_VALUE);
        lessonBar.getStyleClass().add("progress-lessons");

        VBox progressCard = new VBox(
                10,
                progressCaption,
                progressLabel,
                lessonBar
        );
        progressCard.getStyleClass().add("academic-progress-card");

        // Actions
        Button continueLearning = UiTheme.primaryButton("Continue Learning");
        continueLearning.setDisable(true);

        Button journey = UiTheme.secondaryButton("View Academic Journey");
        journey.setOnAction(e -> App.showAcademicJourney());

        HBox actions = new HBox(10, continueLearning, journey);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getStyleClass().add("academic-actions");

        VBox body = new VBox(
                10,
                eyebrow,
                heading,
                subtitle,
                stats,
                progressCard,
                actions
        );

        body.getStyleClass().add("dashboard-content");
        body.setFillWidth(true);

        int userId = user.getId();

        Thread worker = new Thread(() -> {
            try {
                int xp = AcademicProgress.xp(userId);

                Map<String, AcademicProgress.Attempt> attempts =
                        AcademicProgress.attempts(userId);

                Platform.runLater(() -> showProgress(
                        levelLabel,
                        xpLabel,
                        xpBar,
                        coinLabel,
                        progressLabel,
                        lessonBar,
                        continueLearning,
                        xp,
                        attempts
                ));

            } catch (SQLException ex) {
                String message = Database.explain(ex);

                Platform.runLater(() -> {
                    progressLabel.setText(message);
                    continueLearning.setDisable(true);
                });
            }
        }, "afterclass-academic-dash");

        worker.setDaemon(true);
        worker.start();

        fadeIn(body);

        return SceneFrame.dashboardHubCompact("Academic", body);
    }

    private static void showProgress(
            Label levelLabel,
            Label xpLabel,
            ProgressBar xpBar,
            Label coinLabel,
            Label progressLabel,
            ProgressBar lessonBar,
            Button continueLearning,
            int xp,
            Map<String, AcademicProgress.Attempt> attempts
    ) {
        int level = 1 + xp / 100;
        int into = xp % 100;

        levelLabel.setText("Level " + level);
        xpLabel.setText(into + " / 100 XP");
        xpBar.setProgress(into / 100.0);

        coinLabel.setText(String.valueOf(PlayerSession.points()));

        int passed = AcademicProgress.passedLessonCount(attempts);
        int total = AcademicCatalog.lessons().size();

        progressLabel.setText(passed + " of " + total + " lessons passed");
        lessonBar.setProgress(total == 0 ? 0 : passed / (double) total);

        String next = AcademicProgress.nextActivityId(attempts);

        if (next == null) {
            continueLearning.setText("Journey Complete");
            continueLearning.setDisable(true);
            return;
        }

        continueLearning.setDisable(false);

        if (AcademicCatalog.isExam(next)) {
            continueLearning.setText("Continue to Examination");
            continueLearning.setOnAction(e -> App.showAcademicExam());
        } else {
            continueLearning.setText("Continue Learning");
            continueLearning.setOnAction(e -> App.showAcademicLesson(next));
        }
    }

    private static void fadeIn(Parent node) {
        node.setOpacity(0);

        FadeTransition fade = new FadeTransition(
                Duration.millis(220),
                node
        );

        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }
}