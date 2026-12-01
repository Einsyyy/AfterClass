package com.afterclass.pages;

import com.afterclass.AcademicCatalog;
import com.afterclass.AcademicProgress;
import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.animation.FadeTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.Map;

/** Year 1 path: three subjects, two lessons each, then the examination. */
public final class AcademicJourneyPage {

    private AcademicJourneyPage() {
    }

    public static Parent create(String focusId) {
        User user = User.current();
        if (user == null) {
            UiTheme.warn("Academic Journey", "Log in first.");
            return HomePage.create();
        }

        Label yearHeading = new Label(AcademicCatalog.YEAR.toUpperCase());
        yearHeading.getStyleClass().add("academic-journey-year");
        Label semesterHeading = new Label(AcademicCatalog.SEMESTER);
        semesterHeading.getStyleClass().add("academic-journey-semester");
        Label pathHint = new Label("Pass a lesson to open the next one");
        pathHint.getStyleClass().add("academic-journey-path-hint");
        pathHint.setWrapText(true);
        Label status = new Label("Loading your path…");
        status.getStyleClass().add("academic-journey-status");
        status.setWrapText(true);

        VBox tracks = new VBox(14);
        tracks.setFillWidth(true);

        Button back = UiTheme.secondaryButton("Back to dashboard");
        back.setOnAction(e -> App.showCampaign());

        VBox yearBlock = new VBox(2, yearHeading, semesterHeading, pathHint);
        VBox body = new VBox(14, yearBlock, status, tracks, back);
        body.setPadding(new Insets(4, 4, 8, 4));
        body.setFillWidth(true);
        body.getStyleClass().add("dashboard-content-fit");

        int userId = user.getId();
        Thread worker = new Thread(() -> {
            try {
                Map<String, AcademicProgress.Attempt> attempts = AcademicProgress.attempts(userId);
                Platform.runLater(() -> fill(tracks, status, attempts, focusId));
            } catch (SQLException ex) {
                String message = Database.explain(ex);
                Platform.runLater(() -> status.setText(message));
            }
        }, "afterclass-academic-journey");
        worker.setDaemon(true);
        worker.start();

        body.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), body);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        return SceneFrame.dashboardHubMedium("Academic", body, true);
    }

    private static void fill(
            VBox tracks,
            Label status,
            Map<String, AcademicProgress.Attempt> attempts,
            String focusId) {
        tracks.getChildren().clear();
        int passed = AcademicProgress.passedLessonCount(attempts);
        status.setText(passed + " of " + AcademicCatalog.lessons().size() + " lessons passed");

        for (AcademicCatalog.SubjectTrack subject : AcademicCatalog.subjects()) {
            Label heading = new Label(subject.label());
            heading.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 18px; -fx-font-weight: bold;");
            VBox card = new VBox(10, heading);
            card.setPadding(new Insets(16));
            card.setStyle(panelStyle(false));
            for (AcademicCatalog.Lesson lesson : subject.lessons()) {
                card.getChildren().add(lessonRow(lesson, attempts, focusId, status));
            }
            tracks.getChildren().add(card);
        }
        tracks.getChildren().add(examRow(attempts, focusId, status));
    }

    private static VBox lessonRow(
            AcademicCatalog.Lesson lesson,
            Map<String, AcademicProgress.Attempt> attempts,
            String focusId,
            Label status) {
        boolean unlocked = AcademicProgress.lessonUnlocked(attempts, lesson);
        AcademicProgress.Attempt attempt = attempts.get(lesson.id());
        boolean passed = attempt != null && attempt.passed();
        boolean focus = lesson.id().equals(focusId);

        Label name = new Label(lesson.title());
        name.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px; -fx-font-weight: bold;");
        Label detail = new Label(lessonDetail(unlocked, passed, attempt));
        detail.setStyle("-fx-text-fill: #5A4545; -fx-font-size: 12px;");
        Label stars = new Label(unlocked ? starText(attempt) : "Locked");
        stars.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 14px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox row = new HBox(12, new VBox(2, name, detail), spacer, stars);
        row.setAlignment(Pos.CENTER_LEFT);

        VBox box = new VBox(row);
        box.setPadding(new Insets(10, 12, 10, 12));
        box.setStyle(rowStyle(focus, unlocked));
        box.setOpacity(unlocked ? 1 : 0.55);
        box.setOnMouseClicked(e -> {
            if (!unlocked) {
                status.setText("Pass the previous lesson to unlock " + lesson.title() + ".");
                return;
            }
            App.showAcademicLesson(lesson.id());
        });
        return box;
    }

    private static VBox examRow(
            Map<String, AcademicProgress.Attempt> attempts,
            String focusId,
            Label status) {
        boolean unlocked = AcademicProgress.examUnlocked(attempts);
        AcademicProgress.Attempt attempt = attempts.get(AcademicCatalog.EXAM_ID);
        boolean passed = attempt != null && attempt.passed();
        boolean focus = AcademicCatalog.EXAM_ID.equals(focusId);

        Label name = new Label("Academic Challenge");
        name.setStyle("-fx-text-fill: white; -fx-font-size: 16px; -fx-font-weight: bold;");
        String detailText = !unlocked
                ? "Locked until all six lessons are passed"
                : passed
                        ? "Passed  ·  best " + attempt.bestScore() + " / " + AcademicCatalog.EXAM_SIZE
                        : "Unlocked  ·  pass with " + AcademicCatalog.EXAM_PASS + " of " + AcademicCatalog.EXAM_SIZE;
        Label detail = new Label(detailText);
        detail.setStyle("-fx-text-fill: #F6E7D2; -fx-font-size: 12px;");

        VBox box = new VBox(4, name, detail);
        box.setPadding(new Insets(16));
        box.setStyle(
                "-fx-background-color: " + (focus ? "#9A161C" : "#751C2B") + ";"
                        + "-fx-background-radius: 16;"
                        + "-fx-border-color: #F3E6C8;"
                        + "-fx-border-radius: 16;"
                        + "-fx-border-width: " + (focus ? 3 : 1) + ";"
        );
        box.setOpacity(unlocked ? 1 : 0.7);
        box.setOnMouseClicked(e -> {
            if (!unlocked) {
                status.setText("The examination unlocks after every lesson is passed.");
                return;
            }
            App.showAcademicExam();
        });
        return box;
    }

    private static String lessonDetail(boolean unlocked, boolean passed, AcademicProgress.Attempt attempt) {
        if (!unlocked) {
            return "Locked";
        }
        if (attempt == null) {
            return "Ready";
        }
        if (passed) {
            return "Passed  ·  best " + attempt.bestScore() + " / " + AcademicCatalog.LESSON_SIZE;
        }
        return "In progress  ·  best " + attempt.bestScore() + " / " + AcademicCatalog.LESSON_SIZE;
    }

    private static String starText(AcademicProgress.Attempt attempt) {
        int stars = attempt == null ? 0 : AcademicCatalog.stars(attempt.bestScore());
        StringBuilder text = new StringBuilder();
        for (int i = 1; i <= AcademicCatalog.LESSON_SIZE; i++) {
            text.append(i <= stars ? "★" : "☆");
        }
        return text.toString();
    }

    private static String panelStyle(boolean focus) {
        return SceneFrame.innerCard()
                + "-fx-border-width: " + (focus ? 3 : 2) + ";"
                + "-fx-border-color: " + (focus ? "#751C2B" : "#3A2A22") + ";";
    }

    private static String rowStyle(boolean focus, boolean unlocked) {
        return "-fx-background-color: " + (unlocked ? "#FBF3E4" : "#E7D6BD") + ";"
                + "-fx-background-radius: 12;"
                + "-fx-border-color: " + (focus ? "#751C2B" : "#3A2A22") + ";"
                + "-fx-border-radius: 12;"
                + "-fx-border-width: " + (focus ? 3 : 1) + ";"
                + "-fx-cursor: hand;";
    }
}
