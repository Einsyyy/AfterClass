package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.SoloHistory;
import com.afterclass.SoloMedia;
import com.afterclass.SoloQuestion;
import com.afterclass.SoloQuiz;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.AudioManager;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Play through a saved solo quiz — polished layout, same scoring flow. */
public final class SoloPlayPage {

    public static Parent create(int quizId) {
        return new SoloPlayPage(quizId).getView();
    }

    private final SoloQuiz quiz;
    private final List<SoloQuestion> questions;
    private final List<SoloHistory.AnsweredItem> answered = new ArrayList<>();

    private final Label quizNameLabel = new Label();
    private final Label questionIndexLabel = new Label();
    private final ProgressBar questionProgressBar = new ProgressBar(0);
    private final Label helper = new Label("Select your answer");
    private final Label prompt = new Label();
    private final ImageView questionImage = new ImageView();
    private final Button[] choiceButtons = new Button[4];
    private final Label feedback = new Label(" ");
    private final Button nextButton = new Button("Next");

    private int index;
    private int score;
    private boolean locked;
    private boolean recorded;
    private boolean advancing;

    public SoloPlayPage(int quizId) {
        User user = User.current();
        SoloQuiz loaded = user == null ? null : SoloQuiz.find(user.getId(), quizId);
        if (loaded == null) {
            throw new IllegalArgumentException("Quiz not found.");
        }
        this.quiz = loaded;
        this.questions = quiz.getQuestions();
        initChoiceButtons();
    }

    public SoloPlayPage(SoloQuiz quiz) {
        if (quiz == null) {
            throw new IllegalArgumentException("Quiz is required.");
        }
        this.quiz = quiz;
        this.questions = quiz.getQuestions();
        initChoiceButtons();
    }

    private void initChoiceButtons() {
        for (int i = 0; i < 4; i++) {
            final int choiceIndex = i;
            choiceButtons[i] = new Button(" ");
            choiceButtons[i].setWrapText(true);
            choiceButtons[i].setMaxWidth(Double.MAX_VALUE);
            choiceButtons[i].setMinHeight(72);
            choiceButtons[i].setPrefHeight(Region.USE_COMPUTED_SIZE);
            choiceButtons[i].setContentDisplay(ContentDisplay.TOP);
            choiceButtons[i].getStyleClass().add("solo-play-choice");
            choiceButtons[i].setOnAction(event -> pick(choiceIndex));
        }
    }

    public Parent getView() {
        Button quit = new Button("← Quit");
        quit.getStyleClass().add("solo-back-link");
        quit.setOnAction(event -> leave());

        quizNameLabel.getStyleClass().add("solo-play-quiz-name");
        questionIndexLabel.getStyleClass().add("solo-play-progress-text");
        questionProgressBar.getStyleClass().add("solo-play-progress-bar");
        questionProgressBar.setMaxWidth(Double.MAX_VALUE);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(12, quizNameLabel, headerSpacer, questionIndexLabel);
        headerRow.setAlignment(Pos.CENTER_LEFT);
        headerRow.setMaxWidth(Double.MAX_VALUE);

        VBox header = new VBox(8, quit, headerRow, questionProgressBar);
        header.getStyleClass().add("solo-play-header");

        helper.getStyleClass().add("solo-play-helper");
        helper.setWrapText(true);

        prompt.setWrapText(true);
        prompt.getStyleClass().add("solo-play-question-text");

        questionImage.setPreserveRatio(true);
        questionImage.setFitWidth(340);
        questionImage.setFitHeight(160);
        questionImage.getStyleClass().add("solo-play-question-image");

        VBox questionCard = new VBox(12, prompt, questionImage);
        questionCard.getStyleClass().add("solo-play-question-card");
        questionCard.setAlignment(Pos.CENTER);
        questionCard.setMaxWidth(Double.MAX_VALUE);

        GridPane choices = new GridPane();
        choices.getStyleClass().add("solo-play-choice-grid");
        choices.setHgap(12);
        choices.setVgap(12);
        ColumnConstraints leftCol = new ColumnConstraints();
        leftCol.setPercentWidth(50);
        ColumnConstraints rightCol = new ColumnConstraints();
        rightCol.setPercentWidth(50);
        choices.getColumnConstraints().addAll(leftCol, rightCol);
        for (int i = 0; i < 4; i++) {
            choices.add(choiceButtons[i], i % 2, i / 2);
            GridPane.setHgrow(choiceButtons[i], Priority.ALWAYS);
            GridPane.setVgrow(choiceButtons[i], Priority.NEVER);
        }

        feedback.setWrapText(true);
        feedback.getStyleClass().add("solo-play-feedback");

        nextButton.getStyleClass().add("solo-play-next-btn");
        nextButton.setDisable(true);
        nextButton.setOnAction(e -> goToNextQuestion());

        Region footerSpacer = new Region();
        HBox.setHgrow(footerSpacer, Priority.ALWAYS);
        HBox footer = new HBox(12, feedback, footerSpacer, nextButton);
        footer.getStyleClass().add("solo-play-footer");
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(feedback, Priority.SOMETIMES);

        VBox body = new VBox(14, header, helper, questionCard, choices, footer);
        body.getStyleClass().add("solo-play");
        body.setFillWidth(true);
        body.setMaxWidth(Double.MAX_VALUE);
        VBox.setVgrow(questionCard, Priority.NEVER);
        VBox.setVgrow(choices, Priority.NEVER);

        showQuestion();

        return SceneFrame.soloWorkspace(body);
    }

    private void showQuestion() {
        advancing = false;
        locked = false;
        nextButton.setDisable(true);
        nextButton.setText(index >= questions.size() - 1 ? "View Results" : "Next");

        SoloQuestion question = questions.get(index);
        quizNameLabel.setText(quiz.getName());
        questionIndexLabel.setText("Question " + (index + 1) + " of " + questions.size());
        questionProgressBar.setProgress(Math.min(1.0, (double) index / Math.max(1, questions.size())));

        prompt.setText(question.getQuestion().isBlank() ? " " : question.getQuestion());
        Image qImg = loadImage(question.getQuestionImage(), 340, 160);
        questionImage.setImage(qImg);
        questionImage.setManaged(qImg != null);
        questionImage.setVisible(qImg != null);

        helper.setText("Select your answer");
        feedback.setText(" ");
        feedback.getStyleClass().removeAll("solo-play-feedback-correct", "solo-play-feedback-wrong");

        List<String> choiceTexts = question.getChoices();
        for (int i = 0; i < 4; i++) {
            String text = choiceTexts.get(i);
            choiceButtons[i].setText(text == null || text.isBlank() ? " " : text);
            ImageView icon = imageViewFor(question.getChoiceImage(i), 88, 56);
            choiceButtons[i].setGraphic(icon);
            choiceButtons[i].setDisable(false);
            choiceButtons[i].getStyleClass().removeAll(
                    "solo-play-choice-selected",
                    "solo-play-choice-locked");
            if (!choiceButtons[i].getStyleClass().contains("solo-play-choice")) {
                choiceButtons[i].getStyleClass().add("solo-play-choice");
            }
        }
    }

    private void pick(int choiceIndex) {
        if (locked) {
            return;
        }
        locked = true;
        SoloQuestion question = questions.get(index);
        for (Button button : choiceButtons) {
            button.getStyleClass().add("solo-play-choice-locked");
        }
        choiceButtons[choiceIndex].getStyleClass().add("solo-play-choice-selected");
        boolean correct = question.isCorrect(choiceIndex);
        if (correct) {
            score++;
            feedback.getStyleClass().add("solo-play-feedback-correct");
            feedback.setText("Correct! The answer was: " + question.getCorrectChoice());
            playSfx(AudioManager::playCorrectAnswer);
        } else {
            feedback.getStyleClass().add("solo-play-feedback-wrong");
            feedback.setText("Wrong. The correct answer was: " + question.getCorrectChoice());
            playSfx(AudioManager::playIncorrectAnswer);
        }
        helper.setText("Click Next to continue");

        questionProgressBar.setProgress(Math.min(1.0, (double) (index + 1) / Math.max(1, questions.size())));

        String promptText = question.getQuestion().isBlank() ? "[image question]" : question.getQuestion();
        String userChoice = question.getChoices().get(choiceIndex);
        if (userChoice == null || userChoice.isBlank()) {
            userChoice = question.choiceHasImage(choiceIndex) ? "[image]" : "(blank)";
        }
        answered.add(new SoloHistory.AnsweredItem(
                promptText,
                userChoice,
                question.getCorrectChoice(),
                correct));

        nextButton.setDisable(false);
    }

    private void goToNextQuestion() {
        if (advancing) {
            return;
        }
        if (!locked) {
            return;
        }
        advancing = true;
        index++;
        if (index >= questions.size()) {
            playSfx(AudioManager::playQuizComplete);
            saveHistory();
            UiTheme.alert(
                    "Solo result",
                    "Finished \"" + quiz.getName() + "\"!\nScore: " + score + " / " + questions.size());
            leave();
            return;
        }
        showQuestion();
    }

    private void saveHistory() {
        if (recorded) {
            return;
        }
        recorded = true;
        User user = User.current();
        if (user == null) {
            return;
        }
        SoloHistory.recordPlay(user.getId(), quiz.getName(), score, questions.size(), answered);
    }

    private void leave() {
        App.showSolo();
    }

    private static Image loadImage(String relativePath, double maxWidth, double maxHeight) {
        Path path = SoloMedia.resolve(relativePath);
        if (path == null) {
            return null;
        }
        return new Image(path.toUri().toString(), maxWidth, maxHeight, true, true);
    }

    private static ImageView imageViewFor(String relativePath, double maxWidth, double maxHeight) {
        Image image = loadImage(relativePath, maxWidth, maxHeight);
        if (image == null) {
            return null;
        }
        ImageView view = new ImageView(image);
        view.setPreserveRatio(true);
        view.setFitWidth(maxWidth);
        view.setFitHeight(maxHeight);
        return view;
    }

    private static void playSfx(java.util.function.Consumer<AudioManager> action) {
        AudioManager manager = AudioManager.shared();
        if (manager != null) {
            action.accept(manager);
        }
    }
}