package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.SoloMedia;
import com.afterclass.SoloQuestion;
import com.afterclass.SoloQuiz;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

/** Build or edit a solo quiz — mirrors {@code SoloCreateScreen} validation and flow. */
public final class SoloCreatePage {

    public static Parent create() {
        return new SoloCreatePage().getView();
    }

    public static Parent create(int quizId) {
        return new SoloCreatePage(quizId).getView();
    }

    private final int editingQuizId;
    private final boolean returnToList;
    private final String pageTitle;

    private final TextField quizName = new TextField();
    private final TextField questionField = new TextField();
    private final Label questionImageLabel = new Label("Question image: (none)");
    private String questionImage = "";

    private final TextField[] choiceFields = {
            new TextField(), new TextField(), new TextField(), new TextField()
    };
    private final Label[] choiceImageLabels = {
            new Label("(none)"), new Label("(none)"), new Label("(none)"), new Label("(none)")
    };
    private final String[] choiceImages = {"", "", "", ""};
    private final RadioButton[] answerButtons = {
            new RadioButton("A"), new RadioButton("B"), new RadioButton("C"), new RadioButton("D")
    };

    private final ListView<String> questionList = new ListView<>();
    private final List<SoloQuestion> questions = new ArrayList<>();
    private final Label status = new Label(" ");
    private int editingQuestionIndex = -1;

    public SoloCreatePage() {
        this((SoloQuiz) null);
    }

    public SoloCreatePage(int quizId) {
        this(loadQuiz(quizId));
    }

    public SoloCreatePage(SoloQuiz existing) {
        this.editingQuizId = existing == null ? 0 : existing.getId();
        this.returnToList = existing != null;
        this.pageTitle = existing == null ? "Create Quiz" : "Edit Quiz";
        if (existing != null) {
            quizName.setText(existing.getName());
            questions.addAll(existing.getQuestions());
            rebuildList();
            status.setText("Editing \"" + existing.getName() + "\".");
        }
    }

    private static SoloQuiz loadQuiz(int quizId) {
        User user = User.current();
        if (user == null || quizId <= 0) {
            return null;
        }
        return SoloQuiz.find(user.getId(), quizId);
    }

    public Parent getView() {
        status.setWrapText(true);
        status.getStyleClass().add("solo-status");

        Label pageHeading = new Label(pageTitle);
        pageHeading.getStyleClass().add("solo-page-title");

        Label pageHint = new Label(
                editingQuizId > 0
                        ? "Update questions, then save your changes."
                        : "Add questions one at a time, then save the quiz.");
        pageHint.getStyleClass().add("solo-page-subtitle");
        pageHint.setWrapText(true);

        quizName.setPromptText("Enter quiz title");
        HBox.setHgrow(quizName, Priority.ALWAYS);
        VBox detailsSection = section(
                "QUIZ DETAILS",
                new VBox(8, new Label("Quiz name"), quizName));

        ToggleGroup answers = new ToggleGroup();
        for (RadioButton button : answerButtons) {
            button.getStyleClass().add("solo-choice-radio");
            answers.getToggles().add(button);
        }
        answerButtons[0].setSelected(true);

        VBox questionSection = section(
                "QUESTION EDITOR",
                new VBox(
                        8,
                        new Label("Question text (optional if you add an image)"),
                        questionField,
                        buildQuestionImageRow()));

        VBox choicesBox = new VBox(8);
        choicesBox.getChildren().add(new Label("Mark the radio button beside the correct choice."));
        for (int i = 0; i < 4; i++) {
            final int choiceIndex = i;
            Label letter = new Label(String.valueOf((char) ('A' + i)));
            letter.getStyleClass().add("solo-choice-letter");
            HBox choiceRow = new HBox(10, answerButtons[i], letter, choiceFields[i]);
            choiceRow.getStyleClass().add("solo-choice-row");
            choiceRow.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(choiceFields[i], Priority.ALWAYS);
            choicesBox.getChildren().add(choiceRow);
            choicesBox.getChildren().add(buildChoiceImageRow(choiceIndex));
        }

        VBox choicesSection = section("ANSWER CHOICES", choicesBox);

        Button addOrUpdate = UiTheme.primaryButton("Add / Update Question");
        addOrUpdate.setOnAction(event -> addOrUpdateQuestion());
        Button loadSelected = UiTheme.compactButton("Load Selected");
        loadSelected.setOnAction(event -> loadSelected());
        Button removeSelected = UiTheme.compactButton("Remove Selected");
        removeSelected.setOnAction(event -> removeSelected());

        HBox questionActions = new HBox(8, addOrUpdate, loadSelected, removeSelected);
        questionActions.setAlignment(Pos.CENTER_LEFT);
        questionActions.setPadding(new Insets(4, 0, 0, 0));

        VBox editorColumn = new VBox(12, detailsSection, questionSection, choicesSection, questionActions);
        editorColumn.getStyleClass().add("solo-editor-column");
        editorColumn.setFillWidth(true);
        HBox.setHgrow(editorColumn, Priority.ALWAYS);

        questionList.setOnMouseClicked(event -> {
            if (event.getClickCount() >= 1) {
                loadSelected();
            }
        });
        questionList.setPrefHeight(280);
        Label listHint = new Label("Tap a question to load it into the editor.");
        listHint.getStyleClass().add("solo-page-subtitle");
        listHint.setWrapText(true);

        VBox listSection = section("ADDED QUESTIONS", new VBox(8, listHint, questionList));
        VBox.setVgrow(questionList, Priority.ALWAYS);
        listSection.setMinWidth(260);
        listSection.setPrefWidth(280);

        HBox columns = new HBox(16, editorColumn, listSection);
        columns.getStyleClass().add("solo-create-columns");
        columns.setFillHeight(true);
        HBox.setHgrow(editorColumn, Priority.ALWAYS);

        Button save = UiTheme.primaryButton(editingQuizId > 0 ? "Save Changes" : "Save Quiz");
        save.setOnAction(event -> saveQuiz());
        Button back = UiTheme.secondaryButton("Back");
        back.setPrefWidth(140);
        back.setOnAction(event -> leave());

        HBox footer = new HBox(12, save, back);
        footer.getStyleClass().add("solo-footer");
        footer.setAlignment(Pos.CENTER);

        VBox body = new VBox(14, pageHeading, pageHint, columns, status, footer);
        body.getStyleClass().addAll("solo-page", "dashboard-content-fit");
        body.setFillWidth(true);

        return SceneFrame.dashboardHubForm("Solo", body, true);
    }

    private static VBox section(String heading, VBox content) {
        Label cap = new Label(heading);
        cap.getStyleClass().add("solo-section-heading");
        VBox box = new VBox(10, cap, content);
        box.getStyleClass().add("solo-section");
        box.setFillWidth(true);
        return box;
    }

    private HBox buildQuestionImageRow() {
        Button add = UiTheme.compactButton("Add question image");
        add.setPrefWidth(140);
        add.setOnAction(event -> pickAndImport(path -> {
            if (path != null) {
                questionImage = path;
                questionImageLabel.setText("Question image: " + SoloMedia.shortName(path));
            }
        }));
        Button clear = UiTheme.compactButton("Clear");
        clear.setOnAction(event -> {
            questionImage = "";
            questionImageLabel.setText("Question image: (none)");
        });
        HBox buttons = new HBox(8, add, clear);
        HBox row = new HBox(8, questionImageLabel, buttons);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(questionImageLabel, Priority.ALWAYS);
        return row;
    }

    private HBox buildChoiceImageRow(int choiceIndex) {
        Button addImage = UiTheme.compactButton("Image");
        addImage.setOnAction(event -> pickAndImport(path -> {
            if (path != null) {
                choiceImages[choiceIndex] = path;
                choiceImageLabels[choiceIndex].setText(SoloMedia.shortName(path));
            }
        }));
        Button clearImage = UiTheme.compactButton("Clear");
        clearImage.setOnAction(event -> {
            choiceImages[choiceIndex] = "";
            choiceImageLabels[choiceIndex].setText("(none)");
        });
        HBox buttons = new HBox(8, addImage, clearImage);
        HBox row = new HBox(8, choiceImageLabels[choiceIndex], buttons);
        row.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(choiceImageLabels[choiceIndex], Priority.ALWAYS);
        row.setPadding(new Insets(0, 0, 4, 24));
        return row;
    }

    private void pickAndImport(Consumer<String> onResult) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose an image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        File file = chooser.showOpenDialog(null);
        if (file == null) {
            onResult.accept(null);
            return;
        }
        Path source = file.toPath();
        String name = file.getName().toLowerCase(Locale.ROOT);
        String extension = ".png";
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            extension = name.substring(dot);
        }
        try {
            Files.createDirectories(SoloMedia.mediaFolder());
            Path target = SoloMedia.mediaFolder().resolve(UUID.randomUUID() + extension);
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
            String relative = Path.of("assets", "solo", "media", target.getFileName().toString())
                    .toString()
                    .replace('\\', '/');
            onResult.accept(relative);
        } catch (IOException ex) {
            onResult.accept(null);
        }
    }

    private void addOrUpdateQuestion() {
        String prompt = questionField.getText() == null ? "" : questionField.getText().trim();
        if (prompt.isEmpty() && !SoloMedia.hasImage(questionImage)) {
            status.setText("Enter question text or add a question image.");
            return;
        }
        List<String> choices = new ArrayList<>();
        List<String> images = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String choice = choiceFields[i].getText() == null ? "" : choiceFields[i].getText().trim();
            String image = choiceImages[i] == null ? "" : choiceImages[i];
            if (choice.isEmpty() && !SoloMedia.hasImage(image)) {
                status.setText("Choice " + (char) ('A' + i) + " needs text or an image.");
                return;
            }
            choices.add(choice);
            images.add(image);
        }
        int answer = -1;
        for (int i = 0; i < answerButtons.length; i++) {
            if (answerButtons[i].isSelected()) {
                answer = i;
                break;
            }
        }
        if (answer < 0) {
            status.setText("Mark the correct answer with the radio button.");
            return;
        }
        SoloQuestion question = new SoloQuestion(prompt, questionImage, choices, images, answer);
        if (editingQuestionIndex >= 0 && editingQuestionIndex < questions.size()) {
            questions.set(editingQuestionIndex, question);
            status.setText("Question updated.");
        } else {
            questions.add(question);
            status.setText("Question added (" + questions.size() + " total).");
        }
        rebuildList();
        clearEditor();
    }

    private void loadSelected() {
        int selected = questionList.getSelectionModel().getSelectedIndex();
        if (selected < 0) {
            status.setText("Select a question to load.");
            return;
        }
        SoloQuestion question = questions.get(selected);
        editingQuestionIndex = selected;
        questionField.setText(question.getQuestion());
        questionImage = question.getQuestionImage();
        questionImageLabel.setText("Question image: " + SoloMedia.shortName(questionImage));
        for (int i = 0; i < 4; i++) {
            choiceFields[i].setText(question.getChoices().get(i));
            choiceImages[i] = question.getChoiceImage(i);
            choiceImageLabels[i].setText(SoloMedia.shortName(choiceImages[i]));
        }
        answerButtons[question.getAnswer()].setSelected(true);
        status.setText("Loaded question " + (selected + 1) + ". Edit it, then click Add / update question to apply.");
    }

    private void removeSelected() {
        int selected = questionList.getSelectionModel().getSelectedIndex();
        if (selected < 0) {
            status.setText("Select a question in the list to remove.");
            return;
        }
        questions.remove(selected);
        editingQuestionIndex = -1;
        rebuildList();
        status.setText("Question removed (" + questions.size() + " left).");
    }

    private void rebuildList() {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < questions.size(); i++) {
            lines.add((i + 1) + ". " + questions.get(i).summary());
        }
        questionList.getItems().setAll(lines);
    }

    private void clearEditor() {
        editingQuestionIndex = -1;
        questionField.clear();
        questionImage = "";
        questionImageLabel.setText("Question image: (none)");
        for (int i = 0; i < 4; i++) {
            choiceFields[i].clear();
            choiceImages[i] = "";
            choiceImageLabels[i].setText("(none)");
        }
        answerButtons[0].setSelected(true);
        questionField.requestFocus();
    }

    private void saveQuiz() {
        User user = User.current();
        if (user == null) {
            status.setText("Log in first.");
            return;
        }
        String message = SoloQuiz.save(user.getId(), editingQuizId, quizName.getText(), questions);
        status.setText(message);
        if (message.startsWith("Saved") || message.startsWith("Updated")) {
            UiTheme.alert("Solo quiz", message);
            leave();
        }
    }

    private void leave() {
        if (returnToList) {
            App.showSoloList();
        } else {
            App.showSolo();
        }
    }
}