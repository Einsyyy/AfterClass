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
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.Map;

/** Lesson reading. The quiz itself is a later step; this screen only opens the door to it. */
public final class AcademicLessonPage {

    private AcademicLessonPage() {
    }

    public static Parent create(String lessonId) {
        User user = User.current();
        AcademicCatalog.Lesson lesson = AcademicCatalog.lesson(lessonId);
        if (user == null) {
            UiTheme.warn("Lesson", "Log in first.");
            return HomePage.create();
        }
        if (lesson == null) {
            UiTheme.warn("Lesson", "That lesson is not in this semester.");
            return AcademicJourneyPage.create(null);
        }

        AcademicCatalog.SubjectTrack subject = AcademicCatalog.subject(lesson.subjectId());
        String subjectLabel = subject == null ? lesson.subjectId() : subject.label();

        Label eyebrow = new Label(subjectLabel + "  ·  " + AcademicCatalog.YEAR + "  ·  " + AcademicCatalog.SEMESTER);
        eyebrow.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 12px; -fx-font-weight: bold;");
        Label title = UiTheme.title(lesson.title());
        Label state = new Label("Checking this lesson…");
        state.setStyle("-fx-text-fill: #5A4545;");

        VBox sections = new VBox(12);

        Button back = UiTheme.secondaryButton("Back to Journey");
        back.setPrefWidth(180);
        back.setOnAction(e -> App.showAcademicJourney(lesson.id()));

        AcademicCatalog.Lesson prior = AcademicCatalog.previous(lesson);
        Button previous = UiTheme.compactButton("Previous lesson");
        previous.setVisible(prior != null);
        previous.setManaged(prior != null);
        if (prior != null) {
            AcademicCatalog.Lesson earlier = prior;
            previous.setOnAction(e -> App.showAcademicLesson(earlier.id()));
        }

        AcademicCatalog.Lesson following = AcademicCatalog.next(lesson);
        Button next = UiTheme.compactButton("Next lesson");
        next.setVisible(following != null);
        next.setManaged(following != null);
        next.setDisable(true);

        Button quiz = UiTheme.primaryButton("Start Quiz");
        quiz.setDisable(true);
        quiz.setOnAction(e -> App.showAcademicQuiz(lesson.id()));

        HBox nav = new HBox(10, back, previous, next, quiz);
        nav.setAlignment(Pos.CENTER_LEFT);

        VBox page = new VBox(14, eyebrow, title, state, sections, nav);
        page.setPadding(new Insets(8, 4, 8, 4));
        page.setFillWidth(true);
        page.getStyleClass().add("dashboard-content-fit");

        int userId = user.getId();
        Thread worker = new Thread(() -> {
            try {
                Map<String, AcademicProgress.Attempt> attempts = AcademicProgress.attempts(userId);
                Platform.runLater(() -> applyState(lesson, following, attempts, state, sections, next, quiz));
            } catch (SQLException ex) {
                String message = Database.explain(ex);
                Platform.runLater(() -> state.setText(message));
            }
        }, "afterclass-academic-lesson");
        worker.setDaemon(true);
        worker.start();

        page.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), page);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        return SceneFrame.dashboardHubMedium("Academic", page, true);
    }

    private static void applyState(
            AcademicCatalog.Lesson lesson,
            AcademicCatalog.Lesson following,
            Map<String, AcademicProgress.Attempt> attempts,
            Label state,
            VBox sections,
            Button next,
            Button quiz) {
        boolean unlocked = AcademicProgress.lessonUnlocked(attempts, lesson);
        AcademicProgress.Attempt attempt = attempts.get(lesson.id());
        boolean passed = attempt != null && attempt.passed();
        if (!unlocked) {
            state.setText("Locked. Pass the previous lesson first.");
            sections.getChildren().setAll(section("Locked", "This reading stays closed until the lesson before it is passed."));
            quiz.setDisable(true);
            if (next != null) {
                next.setDisable(true);
            }
            return;
        }
        if (passed) {
            int stars = AcademicCatalog.stars(attempt.bestScore());
            state.setText("Passed  ·  best " + attempt.bestScore() + " / " + AcademicCatalog.LESSON_SIZE
                    + "  ·  " + stars + " stars");
        } else if (attempt == null) {
            state.setText("Ready to read");
        } else {
            state.setText("In progress  ·  best " + attempt.bestScore() + " / " + AcademicCatalog.LESSON_SIZE);
        }
        sections.getChildren().setAll(
                section("Explanation", lesson.explanation()),
                section("Worked example", lesson.example()),
                takeaways(lesson));
        quiz.setDisable(false);
        if (following != null && next != null) {
            boolean nextOpen = AcademicProgress.lessonUnlocked(attempts, following);
            next.setDisable(!nextOpen);
            if (nextOpen) {
                next.setOnAction(e -> App.showAcademicLesson(following.id()));
            }
        }
    }

    private static VBox section(String heading, String body) {
        Label title = new Label(heading);
        title.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 13px; -fx-font-weight: bold;");
        Label text = new Label(body);
        text.setWrapText(true);
        text.setMaxWidth(560);
        text.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px;");
        VBox card = new VBox(6, title, text);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setMaxWidth(620);
        card.setStyle(
                "-fx-background-color: #F6E7D2;"
                        + "-fx-background-radius: 16;"
                        + "-fx-border-color: #751C2B;"
                        + "-fx-border-radius: 16;"
                        + "-fx-border-width: 2;"
        );
        return card;
    }

    private static VBox takeaways(AcademicCatalog.Lesson lesson) {
        VBox lines = new VBox(4);
        for (String point : lesson.takeaways()) {
            Label line = new Label("•  " + point);
            line.setWrapText(true);
            line.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px;");
            lines.getChildren().add(line);
        }
        Label title = new Label("Key takeaways");
        title.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 13px; -fx-font-weight: bold;");
        VBox card = new VBox(6, title, lines);
        card.setPadding(new Insets(14, 16, 14, 16));
        card.setMaxWidth(620);
        card.setStyle(
                "-fx-background-color: #F6E7D2;"
                        + "-fx-background-radius: 16;"
                        + "-fx-border-color: #751C2B;"
                        + "-fx-border-radius: 16;"
                        + "-fx-border-width: 2;"
        );
        return card;
    }
}
