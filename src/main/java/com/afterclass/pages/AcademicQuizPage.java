package com.afterclass.pages;

import com.afterclass.AcademicCatalog;
import com.afterclass.AcademicProgress;
import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.Question;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.AudioManager;
import com.afterclass.components.SceneFrame;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Lesson or exam quiz — ten questions per lesson, interactive card layout. */
public final class AcademicQuizPage {

    private AcademicQuizPage() {
    }

    public static Parent create(String lessonId) {
        User user = User.current();
        AcademicCatalog.Lesson lesson = AcademicCatalog.lesson(lessonId);
        if (user == null) {
            UiTheme.warn("Quiz", "Log in first.");
            return HomePage.create();
        }
        if (lesson == null) {
            UiTheme.warn("Quiz", "That lesson is not in this semester.");
            return AcademicJourneyPage.create(null);
        }
        List<Question> questions;
        try {
            questions = AcademicCatalog.questionsFor(lesson.id());
        } catch (IOException ex) {
            UiTheme.error("Quiz", ex.getMessage());
            return AcademicLessonPage.create(lesson.id());
        }
        return new Run(user.getId(), lesson, questions, false).build();
    }

    public static Parent createExam() {
        User user = User.current();
        if (user == null) {
            UiTheme.warn("Examination", "Log in first.");
            return HomePage.create();
        }
        List<Question> questions;
        try {
            questions = AcademicCatalog.examQuestions();
        } catch (IOException ex) {
            UiTheme.error("Examination", ex.getMessage());
            return AcademicExamPage.create();
        }
        return new Run(user.getId(), null, questions, true).build();
    }

    private static final class Run {

        private final int userId;
        private final AcademicCatalog.Lesson lesson;
        private final List<Question> questions;
        private final Label contextLabel = new Label();
        private final Label counterLabel = new Label();
        private final ProgressBar progressBar = new ProgressBar(0);
        private final Label prompt = new Label();
        private final GridPane choiceGrid = new GridPane();
        private final Label feedback = new Label(" ");
        private final Button next = new Button("NEXT QUESTION");
        private final List<Button> choiceButtons = new ArrayList<>();
        private int index;
        private int correctCount;
        private boolean answered;

        private final boolean exam;
        private final String titleText;
        private final String subjectLabel;

        private Run(int userId, AcademicCatalog.Lesson lesson, List<Question> questions, boolean exam) {
            this.userId = userId;
            this.lesson = lesson;
            this.questions = questions;
            this.exam = exam;
            this.titleText = exam ? "Academic Challenge" : lesson.title();
            if (exam) {
                this.subjectLabel = "Mathematics · Science · English";
            } else {
                AcademicCatalog.SubjectTrack track = AcademicCatalog.subject(lesson.subjectId());
                this.subjectLabel = track == null ? lesson.subjectId() : track.label();
            }
        }

        private Parent build() {
            contextLabel.getStyleClass().add("academic-quiz-context");
            counterLabel.getStyleClass().add("academic-quiz-counter");
            progressBar.getStyleClass().add("academic-quiz-progress");
            progressBar.setMaxWidth(Double.MAX_VALUE);
            prompt.getStyleClass().add("academic-quiz-question-text");
            prompt.setWrapText(true);
            choiceGrid.getStyleClass().add("academic-quiz-choice-grid");
            choiceGrid.setHgap(12);
            choiceGrid.setVgap(12);
            ColumnConstraints leftCol = new ColumnConstraints();
            leftCol.setPercentWidth(50);
            ColumnConstraints rightCol = new ColumnConstraints();
            rightCol.setPercentWidth(50);
            choiceGrid.getColumnConstraints().addAll(leftCol, rightCol);

            feedback.getStyleClass().add("academic-quiz-feedback");
            feedback.setWrapText(true);

            next.getStyleClass().add("academic-quiz-next-btn");
            next.setDisable(true);
            next.setOnAction(e -> advance());

            Button leave = new Button(exam ? "← Back to introduction" : "← Back to lesson");
            leave.getStyleClass().add("academic-quiz-leave");
            leave.setOnAction(e -> {
                if (exam) {
                    App.showAcademicExam();
                } else {
                    App.showAcademicLesson(lesson.id());
                }
            });

            VBox questionCard = new VBox(prompt);
            questionCard.getStyleClass().add("academic-quiz-question-card");
            questionCard.setAlignment(Pos.CENTER);

            Region footerSpacer = new Region();
            HBox.setHgrow(footerSpacer, Priority.ALWAYS);
            HBox footer = new HBox(12, feedback, footerSpacer, next);
            footer.setAlignment(Pos.CENTER_RIGHT);
            footer.setMaxWidth(Double.MAX_VALUE);

            VBox body = new VBox(
                    14,
                    leave,
                    contextLabel,
                    counterLabel,
                    progressBar,
                    questionCard,
                    choiceGrid,
                    footer);
            body.getStyleClass().add("academic-quiz");
            body.setFillWidth(true);
            body.setMaxWidth(Double.MAX_VALUE);

            showQuestion();
            return SceneFrame.dashboardHubForm("Academic", body, false);
        }

        private void showQuestion() {
            answered = false;
            Question question = questions.get(index);
            contextLabel.setText(subjectLabel + "  ·  " + titleText);
            counterLabel.setText("QUESTION " + (index + 1) + " OF " + questions.size());
            progressBar.setProgress((index + 1) / (double) questions.size());
            prompt.setText(question.getQuestion());
            feedback.setText("Choose one answer.");
            feedback.getStyleClass().removeAll("academic-quiz-feedback-correct", "academic-quiz-feedback-wrong");
            next.setDisable(true);
            next.setText(index + 1 == questions.size() ? "SEE RESULTS" : "NEXT QUESTION");

            choiceGrid.getChildren().clear();
            choiceButtons.clear();
            List<String> options = question.getChoices();
            int slots = Math.min(4, options.size());
            for (int i = 0; i < slots; i++) {
                int choice = i;
                Button button = new Button(options.get(i));
                button.setWrapText(true);
                button.setMaxWidth(Double.MAX_VALUE);
                button.setMinHeight(76);
                button.getStyleClass().setAll("academic-quiz-choice");
                button.setOnAction(e -> choose(choice));
                choiceButtons.add(button);
                choiceGrid.add(button, i % 2, i / 2);
                GridPane.setHgrow(button, Priority.ALWAYS);
            }
        }

        private void choose(int choice) {
            if (answered) {
                return;
            }
            answered = true;
            Question question = questions.get(index);
            boolean right = question.isCorrect(choice);
            if (right) {
                correctCount++;
            }
            for (Button button : choiceButtons) {
                button.getStyleClass().add("academic-quiz-choice-locked");
            }
            choiceButtons.get(choice).getStyleClass().add("academic-quiz-choice-selected");
            if (right) {
                feedback.getStyleClass().add("academic-quiz-feedback-correct");
                feedback.setText("Correct!");
                playSfx(AudioManager::playCorrectAnswer);
            } else {
                feedback.getStyleClass().add("academic-quiz-feedback-wrong");
                feedback.setText("Not quite! The answer is " + question.getCorrectChoice() + ".");
                playSfx(AudioManager::playIncorrectAnswer);
            }
            next.setDisable(false);
        }

        private void advance() {
            if (!answered) {
                return;
            }
            if (index + 1 < questions.size()) {
                index++;
                showQuestion();
                return;
            }
            playSfx(AudioManager::playQuizComplete);
            next.setDisable(true);
            feedback.setText("Saving your result…");
            int score = correctCount;
            Thread worker = new Thread(() -> {
                try {
                    AcademicProgress.Outcome outcome = exam
                            ? AcademicProgress.recordExam(userId, score)
                            : AcademicProgress.recordLesson(userId, lesson.id(), score);
                    Platform.runLater(() -> {
                        if (exam) {
                            App.showAcademicExamResults(outcome);
                        } else {
                            App.showAcademicResults(lesson.id(), outcome);
                        }
                    });
                } catch (SQLException ex) {
                    String message = Database.explain(ex);
                    Platform.runLater(() -> {
                        feedback.setText(message);
                        next.setDisable(false);
                    });
                }
            }, "afterclass-academic-score");
            worker.setDaemon(true);
            worker.start();
        }

        private static void playSfx(java.util.function.Consumer<AudioManager> action) {
            AudioManager manager = AudioManager.shared();
            if (manager != null) {
                action.accept(manager);
            }
        }
    }
}