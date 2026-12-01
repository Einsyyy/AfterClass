package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.CampaignProgress;
import com.afterclass.Database;
import com.afterclass.Question;
import com.afterclass.QuestionBank;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.AudioManager;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public final class QuizPage {

    private final QuestionBank.Subject mode;
    private final List<Question> questions;
    private final Label progress = new Label();
    private final Label difficultyLabel = new Label();
    private final TextArea prompt = new TextArea();
    private final GridPane choicesPanel = new GridPane();
    private final ToggleGroup choiceGroup = new ToggleGroup();
    private final List<RadioButton> choiceButtons = new ArrayList<>();
    private final Label status = new Label(" ");
    private int index;
    private int sessionScore;
    private int sessionPoints;

    private QuizPage(QuestionBank.Subject mode, List<Question> questions) {
        this.mode = mode;
        this.questions = questions;
    }

    public static Parent create(QuestionBank.Subject subject) {
        User user = User.current();
        if (user == null) {
            UiTheme.warn("Campaign", "Log in first.");
            return HomePage.create();
        }
        try {
            List<Question> unused = QuestionBank.loadUnusedShuffled(user.getId(), subject);
            if (unused.isEmpty()) {
                UiTheme.alert(
                        "Campaign complete",
                        "No unused questions left for " + subject.getLabel() + ".\n"
                                + "Check Game History for what you already cleared."
                );
                return CampaignPage.create();
            }
            QuizPage page = new QuizPage(subject, unused);
            return page.build();
        } catch (IOException | SQLException ex) {
            UiTheme.error(
                    "Campaign error",
                    ex.getMessage() + "\n\nQuestion folders:\n" + QuestionBank.describeFolder()
            );
            return CampaignPage.create();
        }
    }

    private Parent build() {
        progress.setStyle("-fx-padding: 12 12 2 12;");
        difficultyLabel.setStyle("-fx-padding: 0 12 4 12;");
        prompt.setEditable(false);
        prompt.setWrapText(true);
        prompt.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        prompt.setPrefRowCount(4);
        prompt.setStyle("-fx-background-color: transparent; -fx-padding: 8 16 8 16;");
        choicesPanel.setHgap(10);
        choicesPanel.setVgap(10);
        choicesPanel.setPadding(new Insets(8, 24, 8, 24));
        status.setPadding(new Insets(4, 16, 8, 16));

        Button submit = UiTheme.compactButton("Submit answer");
        submit.setOnAction(e -> submitAnswer());
        Button back = UiTheme.secondaryButton("Back to subjects");
        back.setPrefWidth(180);
        back.setPrefHeight(38);
        back.setOnAction(e -> App.showCampaign());
        Button home = UiTheme.secondaryButton("Back to Dashboard");
        home.setPrefWidth(160);
        home.setPrefHeight(38);
        home.setOnAction(e -> App.showDashboard());

        HBox actions = new HBox(12, submit, back, home);
        actions.setAlignment(Pos.CENTER);
        actions.setPadding(new Insets(8));

        VBox top = new VBox(progress, difficultyLabel);
        top.setAlignment(Pos.CENTER);

        VBox bottom = new VBox(8, status, choicesPanel, actions);
        BorderPane content = new BorderPane();
        content.setPadding(new Insets(8));
        content.setTop(top);
        content.setCenter(prompt);
        content.setBottom(bottom);

        showQuestion();
        return SceneFrame.hubWide("Academic", content);
    }

    private void showQuestion() {
        Question question = questions.get(index);
        progress.setText(mode.getLabel()
                + "  •  Question " + (index + 1) + " of " + questions.size()
                + " remaining this run");
        difficultyLabel.setText(question.getSubject().getLabel()
                + "  •  "
                + question.getDifficulty().getLabel()
                + "  (+" + question.getPoints() + " pts)");
        prompt.setText(question.getQuestion());
        choicesPanel.getChildren().clear();
        choiceButtons.clear();
        choiceGroup.getToggles().clear();
        List<String> choices = question.getChoices();
        for (int i = 0; i < choices.size(); i++) {
            RadioButton button = new RadioButton(choices.get(i));
            button.setToggleGroup(choiceGroup);
            button.setWrapText(true);
            choiceButtons.add(button);
            choicesPanel.add(button, i % 2, i / 2);
        }
        status.setText("Session: " + sessionScore + " correct  •  +" + sessionPoints + " pts");
    }

    private void submitAnswer() {
        int selected = -1;
        for (int i = 0; i < choiceButtons.size(); i++) {
            if (choiceButtons.get(i).isSelected()) {
                selected = i;
                break;
            }
        }
        if (selected < 0) {
            status.setText("Choose an answer first.  Session: "
                    + sessionScore + " correct  •  +" + sessionPoints + " pts");
            return;
        }

        Question question = questions.get(index);
        if (question.isCorrect(selected)) {
            sessionScore++;
            playSfx(AudioManager::playCorrectAnswer);
            try {
                int awarded = CampaignProgress.recordCorrect(User.current().getId(), question);
                sessionPoints += awarded;
                status.setText("Correct! +" + awarded + " pts   Session: "
                        + sessionScore + " correct  •  +" + sessionPoints + " pts");
            } catch (SQLException ex) {
                UiTheme.error("Save error", Database.explain(ex));
            }
        } else {
            playSfx(AudioManager::playIncorrectAnswer);
            status.setText("Wrong — this question can appear again later.");
        }

        index++;
        if (index >= questions.size()) {
            playSfx(AudioManager::playQuizComplete);
            UiTheme.alert(
                    "Campaign result",
                    "Run finished for " + mode.getLabel() + "!\n"
                            + "Correct this run: " + sessionScore + " / " + questions.size() + "\n"
                            + "Points earned this run: +" + sessionPoints
            );
            App.showCampaign();
            return;
        }
        showQuestion();
    }

    private static void playSfx(java.util.function.Consumer<AudioManager> action) {
        AudioManager manager = AudioManager.shared();
        if (manager != null) {
            action.accept(manager);
        }
    }
}
