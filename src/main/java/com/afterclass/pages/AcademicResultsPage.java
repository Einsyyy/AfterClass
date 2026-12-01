package com.afterclass.pages;

import com.afterclass.AcademicCatalog;
import com.afterclass.AcademicProgress;
import com.afterclass.App;
import com.afterclass.UiTheme;
import com.afterclass.components.SceneFrame;

import javafx.animation.FadeTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

/** Lesson result. Stars fill in one at a time. Rewards were already saved before this screen opened. */
public final class AcademicResultsPage {

    private AcademicResultsPage() {
    }

    public static Parent create(String lessonId, AcademicProgress.Outcome outcome) {
        AcademicCatalog.Lesson lesson = AcademicCatalog.lesson(lessonId);
        String titleText = lesson == null ? "Lesson" : lesson.title();

        Label title = UiTheme.title(outcome.passed() ? "Lesson passed" : "Keep going");
        Label lessonLabel = UiTheme.subtitle(titleText);
        Label score = new Label(outcome.score() + " / " + outcome.total());
        score.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 36px; -fx-font-weight: bold;");

        int percent = outcome.total() == 0 ? 0 : (int) Math.round(100.0 * outcome.score() / outcome.total());
        Label percentage = new Label(percent + "%");
        percentage.setStyle("-fx-text-fill: #3A2A22; -fx-font-size: 22px; -fx-font-weight: bold;");

        int incorrect = outcome.total() - outcome.score();
        Label breakdown = new Label(outcome.score() + " correct  ·  " + incorrect + " incorrect");
        breakdown.setStyle("-fx-text-fill: #78685D; -fx-font-size: 14px;");

        Label passStatus = new Label(outcome.passed() ? "Passed" : "Did not pass");
        passStatus.setStyle("-fx-text-fill: " + (outcome.passed() ? "#2E6B3A" : "#751C2B")
                + "; -fx-font-size: 14px; -fx-font-weight: bold;");

        HBox stars = new HBox(6);
        stars.setAlignment(Pos.CENTER);
        Label[] marks = new Label[AcademicCatalog.LESSON_SIZE];
        for (int i = 0; i < marks.length; i++) {
            Label star = new Label("☆");
            star.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 32px;");
            star.setOpacity(0.35);
            marks[i] = star;
            stars.getChildren().add(star);
        }

        Label rewards = new Label(rewardLine(outcome));
        rewards.setWrapText(true);
        rewards.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px;");
        Label best = new Label("Best score  ·  " + outcome.bestScore() + " / " + outcome.total());
        best.setStyle("-fx-text-fill: #5A4545;");
        Label unlocked = new Label(unlockedLine(outcome));
        unlocked.setWrapText(true);
        unlocked.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 14px; -fx-font-weight: bold;");

        VBox card = new VBox(8, score, percentage, breakdown, passStatus, stars, rewards, best, unlocked);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(22, 24, 22, 24));
        card.setMaxWidth(520);
        card.setStyle(
                "-fx-background-color: #F6E7D2;"
                        + "-fx-background-radius: 18;"
                        + "-fx-border-color: #751C2B;"
                        + "-fx-border-radius: 18;"
                        + "-fx-border-width: 2;"
        );

        Button retry = UiTheme.secondaryButton("Retry");
        retry.setPrefWidth(160);
        retry.setOnAction(e -> App.showAcademicQuiz(lessonId));
        Button continueOn = UiTheme.primaryButton(outcome.passed() ? "Continue" : "Review lesson");
        continueOn.setPrefWidth(180);
        continueOn.setOnAction(e -> continueFrom(lesson, outcome));
        Button journey = UiTheme.compactButton("Academic Journey");
        journey.setOnAction(e -> App.showAcademicJourney(lessonId));

        HBox actions = new HBox(10, retry, continueOn, journey);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox body = new VBox(16, title, lessonLabel, card, actions);
        body.setPadding(new Insets(24, 28, 24, 28));
        revealStars(marks, outcome.stars());
        return SceneFrame.dashboardHubCompact("Academic", body);
    }

    public static Parent createExam(AcademicProgress.Outcome outcome) {
        boolean adventureComplete = outcome.passed() || outcome.bestScore() >= AcademicCatalog.EXAM_PASS;
        Label title = UiTheme.title(outcome.passed() ? "Examination passed" : "Not yet");
        Label lessonLabel = UiTheme.subtitle("Academic Challenge");
        Label score = new Label(outcome.score() + " / " + outcome.total());
        score.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 36px; -fx-font-weight: bold;");

        HBox stars = new HBox(8);
        stars.setAlignment(Pos.CENTER);
        final int examStarSlots = 5;
        Label[] marks = new Label[examStarSlots];
        for (int i = 0; i < marks.length; i++) {
            Label star = new Label("☆");
            star.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 32px;");
            star.setOpacity(0.35);
            marks[i] = star;
            stars.getChildren().add(star);
        }

        int percent = outcome.total() == 0 ? 0 : (int) Math.round(100.0 * outcome.score() / outcome.total());
        Label percentage = new Label(percent + "%");
        percentage.setStyle("-fx-text-fill: #3A2A22; -fx-font-size: 22px; -fx-font-weight: bold;");

        int incorrect = outcome.total() - outcome.score();
        Label breakdown = new Label(outcome.score() + " correct  ·  " + incorrect + " incorrect");
        breakdown.setStyle("-fx-text-fill: #78685D; -fx-font-size: 14px;");

        Label passStatus = new Label(outcome.passed() ? "Passed" : "Did not pass");
        passStatus.setStyle("-fx-text-fill: " + (outcome.passed() ? "#2E6B3A" : "#751C2B")
                + "; -fx-font-size: 14px; -fx-font-weight: bold;");

        Label rewards = new Label(rewardLine(outcome));
        rewards.setWrapText(true);
        rewards.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px;");
        Label best = new Label("Best score  ·  " + outcome.bestScore() + " / " + outcome.total());
        best.setStyle("-fx-text-fill: #5A4545;");
        Label finished = new Label(adventureComplete
                ? "Academic Adventure complete."
                : "Pass with " + AcademicCatalog.EXAM_PASS + " of " + AcademicCatalog.EXAM_SIZE
                        + " to finish Academic Adventure.");
        finished.setWrapText(true);
        finished.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 14px; -fx-font-weight: bold;");

        VBox card = new VBox(8, score, percentage, breakdown, passStatus, stars, rewards, best, finished);
        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(22, 24, 22, 24));
        card.setMaxWidth(520);
        card.setStyle(
                "-fx-background-color: #F6E7D2;"
                        + "-fx-background-radius: 18;"
                        + "-fx-border-color: #751C2B;"
                        + "-fx-border-radius: 18;"
                        + "-fx-border-width: 2;"
        );

        Button retry = UiTheme.secondaryButton("Retry");
        retry.setPrefWidth(160);
        retry.setOnAction(e -> App.showAcademicExamQuiz());
        Button continueOn = UiTheme.primaryButton(outcome.passed() ? "Continue" : "Review introduction");
        continueOn.setPrefWidth(200);
        continueOn.setOnAction(e -> {
            if (outcome.passed()) {
                App.showAcademicJourney(AcademicCatalog.EXAM_ID);
            } else {
                App.showAcademicExam();
            }
        });
        Button journey = UiTheme.compactButton("Academic Journey");
        journey.setOnAction(e -> App.showAcademicJourney(AcademicCatalog.EXAM_ID));

        HBox actions = new HBox(10, retry, continueOn, journey);
        actions.setAlignment(Pos.CENTER_LEFT);
        VBox body = new VBox(16, title, lessonLabel, card, actions);
        body.setPadding(new Insets(24, 28, 24, 28));
        revealStars(marks, outcome.stars());
        return SceneFrame.dashboardHubCompact("Academic", body);
    }

    private static void continueFrom(AcademicCatalog.Lesson lesson, AcademicProgress.Outcome outcome) {
        if (lesson != null && outcome.passed()) {
            AcademicCatalog.Lesson next = AcademicCatalog.next(lesson);
            if (next != null) {
                App.showAcademicLesson(next.id());
                return;
            }
        }
        if (lesson != null && !outcome.passed()) {
            App.showAcademicLesson(lesson.id());
            return;
        }
        App.showAcademicJourney(lesson == null ? null : lesson.id());
    }

    private static String rewardLine(AcademicProgress.Outcome outcome) {
        if (outcome.xpEarned() == 0 && outcome.coinsEarned() == 0) {
            return outcome.passed()
                    ? "No new rewards. This payout was already collected."
                    : "No rewards on a failed attempt.";
        }
        return "+" + outcome.xpEarned() + " XP    ·    +" + outcome.coinsEarned() + " coins";
    }

    private static String unlockedLine(AcademicProgress.Outcome outcome) {
        if (outcome.unlocked().isEmpty()) {
            return outcome.passed() ? "Nothing new to unlock." : "Pass with "
                    + AcademicCatalog.LESSON_PASS + " of " + AcademicCatalog.LESSON_SIZE + " to open the next lesson.";
        }
        return "Unlocked  ·  " + String.join("  ·  ", outcome.unlocked());
    }

    private static void revealStars(Label[] marks, int earned) {
        SequentialTransition sequence = new SequentialTransition();
        for (int i = 0; i < earned && i < marks.length; i++) {
            Label star = marks[i];
            FadeTransition fade = new FadeTransition(Duration.millis(160), star);
            fade.setFromValue(0.35);
            fade.setToValue(1);
            fade.setOnFinished(e -> star.setText("★"));
            ScaleTransition grow = new ScaleTransition(Duration.millis(160), star);
            grow.setFromX(0.6);
            grow.setFromY(0.6);
            grow.setToX(1);
            grow.setToY(1);
            sequence.getChildren().add(new javafx.animation.ParallelTransition(fade, grow));
        }
        sequence.play();
    }
}
