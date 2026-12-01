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
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.Map;

/** Introduction for the 10-question Academic Challenge. */
public final class AcademicExamPage {

    private AcademicExamPage() {
    }

    public static Parent create() {
        User user = User.current();
        if (user == null) {
            UiTheme.warn("Examination", "Log in first.");
            return HomePage.create();
        }

        Label title = UiTheme.title("Academic Challenge");
        Label subtitle = UiTheme.subtitle(AcademicCatalog.YEAR + "  ·  " + AcademicCatalog.SEMESTER);
        Label state = new Label("Checking whether the examination is open…");
        state.setWrapText(true);
        state.setStyle("-fx-text-fill: #5A4545;");

        VBox facts = new VBox(8,
                fact("Subjects", "Mathematics, Science, and English"),
                fact("Questions", AcademicCatalog.EXAM_SIZE + " fixed questions"),
                fact("Passing score", AcademicCatalog.EXAM_PASS + " of " + AcademicCatalog.EXAM_SIZE));
        facts.setPadding(new Insets(16));
        facts.setMaxWidth(520);
        facts.setStyle(
                "-fx-background-color: #F6E7D2;"
                        + "-fx-background-radius: 16;"
                        + "-fx-border-color: #751C2B;"
                        + "-fx-border-radius: 16;"
                        + "-fx-border-width: 2;"
        );

        Button start = UiTheme.primaryButton("Start Examination");
        start.setDisable(true);
        Button back = UiTheme.secondaryButton("Back to Journey");
        back.setOnAction(e -> App.showAcademicJourney(AcademicCatalog.EXAM_ID));

        VBox body = new VBox(14, title, subtitle, state, facts, start, back);
        body.setPadding(new Insets(24, 28, 24, 28));

        int userId = user.getId();
        Thread worker = new Thread(() -> {
            try {
                Map<String, AcademicProgress.Attempt> attempts = AcademicProgress.attempts(userId);
                Platform.runLater(() -> apply(attempts, state, start));
            } catch (SQLException ex) {
                String message = Database.explain(ex);
                Platform.runLater(() -> state.setText(message));
            }
        }, "afterclass-academic-exam");
        worker.setDaemon(true);
        worker.start();

        body.setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.millis(220), body);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        return SceneFrame.dashboardHubCompact("Academic", body);
    }

    private static void apply(
            Map<String, AcademicProgress.Attempt> attempts,
            Label state,
            Button start) {
        boolean unlocked = AcademicProgress.examUnlocked(attempts);
        AcademicProgress.Attempt attempt = attempts.get(AcademicCatalog.EXAM_ID);
        if (!unlocked) {
            state.setText("Locked. Pass all six lessons to open the Academic Challenge.");
            start.setDisable(true);
            return;
        }
        start.setDisable(false);
        start.setOnAction(e -> App.showAcademicExamQuiz());
        if (attempt != null && attempt.passed()) {
            state.setText("Unlocked and already passed. Best score "
                    + attempt.bestScore() + " / " + AcademicCatalog.EXAM_SIZE
                    + ". You can take it again.");
        } else if (attempt != null) {
            state.setText("Unlocked. Best score so far "
                    + attempt.bestScore() + " / " + AcademicCatalog.EXAM_SIZE + ".");
        } else {
            state.setText("Unlocked. " + AcademicCatalog.examIntro());
        }
    }

    private static Label fact(String name, String value) {
        Label label = new Label(name + "  ·  " + value);
        label.setWrapText(true);
        label.setStyle("-fx-text-fill: #2A1A1A; -fx-font-size: 15px;");
        return label;
    }
}
