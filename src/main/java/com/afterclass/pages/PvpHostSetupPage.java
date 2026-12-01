package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.PvpMedia;
import com.afterclass.PvpQuestion;
import com.afterclass.PvpService;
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
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

public final class PvpHostSetupPage {

    private static final int ENCODE_MAX = 640;

    private PvpHostSetupPage() {
    }

    public static Parent create() {
        Label title = UiTheme.title("Create Lobby");
        title.setMaxWidth(Double.MAX_VALUE);

        TextField quizName = new TextField();
        quizName.setPromptText("Quiz name");
        quizName.getStyleClass().add("pvp-field");
        Spinner<Integer> maxPlayers = new Spinner<>();
        maxPlayers.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(2, 8, 4));
        maxPlayers.setEditable(true);
        maxPlayers.getStyleClass().add("pvp-field");
        Spinner<Integer> timerSeconds = new Spinner<>();
        timerSeconds.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(5, 180, 30, 5));
        timerSeconds.setEditable(true);
        timerSeconds.getStyleClass().add("pvp-field");

        GridPane settings = new GridPane();
        settings.setHgap(10);
        settings.setVgap(10);
        settings.setPadding(new Insets(0, 4, 12, 4));
        settings.getStyleClass().add("pvp-field-row");
        settings.add(fieldLabel("Quiz name"), 0, 0);
        settings.add(quizName, 1, 0);
        settings.add(fieldLabel("Max players (2–8, includes you)"), 0, 1);
        settings.add(maxPlayers, 1, 1);
        settings.add(fieldLabel("Seconds per question"), 0, 2);
        settings.add(timerSeconds, 1, 2);
        javafx.scene.layout.ColumnConstraints col0 = new javafx.scene.layout.ColumnConstraints();
        col0.setMinWidth(148);
        col0.setMaxWidth(180);
        javafx.scene.layout.ColumnConstraints col1 = new javafx.scene.layout.ColumnConstraints();
        col1.setHgrow(javafx.scene.layout.Priority.ALWAYS);
        col1.setFillWidth(true);
        settings.getColumnConstraints().addAll(col0, col1);
        GridPane.setHgrow(quizName, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(maxPlayers, javafx.scene.layout.Priority.ALWAYS);
        GridPane.setHgrow(timerSeconds, javafx.scene.layout.Priority.ALWAYS);
        quizName.setMaxWidth(Double.MAX_VALUE);
        maxPlayers.setMaxWidth(Double.MAX_VALUE);
        timerSeconds.setMaxWidth(Double.MAX_VALUE);

        TextField questionField = new TextField();
        questionField.setPromptText("Question text");
        questionField.getStyleClass().add("pvp-field");
        Label questionImageLabel = new Label("Question image: (none)");
        questionImageLabel.getStyleClass().add("pvp-muted");
        final String[] questionImage = {""};

        TextField[] choiceFields = new TextField[4];
        Label[] choiceImageLabels = new Label[4];
        String[] choiceImages = {"", "", "", ""};
        RadioButton[] answerButtons = new RadioButton[4];
        ToggleGroup answers = new ToggleGroup();

        VBox form = new VBox(8);
        form.setPadding(new Insets(4, 4, 8, 4));
        form.getChildren().add(fieldLabel("Question"));
        form.getChildren().add(questionField);

        HBox questionImageRow = new HBox(8, questionImageLabel);
        questionImageRow.setAlignment(Pos.CENTER_LEFT);
        Button addQuestionImage = UiTheme.compactButton("Add question image");
        Button clearQuestionImage = UiTheme.compactButton("Clear");
        questionImageRow.getChildren().addAll(addQuestionImage, clearQuestionImage);
        form.getChildren().add(questionImageRow);

        addQuestionImage.setOnAction(e -> {
            String data = pickAndEncode(addQuestionImage.getScene().getWindow());
            if (data != null) {
                questionImage[0] = data;
                questionImageLabel.setText("Question image: " + PvpMedia.shortName(data));
            }
        });
        clearQuestionImage.setOnAction(e -> {
            questionImage[0] = "";
            questionImageLabel.setText("Question image: (none)");
        });

        for (int i = 0; i < 4; i++) {
            final int choiceIndex = i;
            answerButtons[i] = new RadioButton(String.valueOf((char) ('A' + i)));
            answerButtons[i].getStyleClass().add("pvp-answer-radio");
            answerButtons[i].setToggleGroup(answers);
            choiceFields[i] = new TextField();
            choiceFields[i].getStyleClass().add("pvp-field");
            choiceImageLabels[i] = new Label("(none)");
            choiceImageLabels[i].getStyleClass().add("pvp-muted");
            form.getChildren().add(fieldLabel("Choice " + (char) ('A' + i)));
            HBox choiceRow = new HBox(8, answerButtons[i], choiceFields[i]);
            choiceRow.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(choiceFields[i], javafx.scene.layout.Priority.ALWAYS);
            form.getChildren().add(choiceRow);

            Button addImage = UiTheme.compactButton("Image");
            Button clearImage = UiTheme.compactButton("Clear");
            HBox imageRow = new HBox(8, choiceImageLabels[i], addImage, clearImage);
            imageRow.setAlignment(Pos.CENTER_LEFT);
            form.getChildren().add(imageRow);

            addImage.setOnAction(ev -> {
                String data = pickAndEncode(addImage.getScene().getWindow());
                if (data != null) {
                    choiceImages[choiceIndex] = data;
                    choiceImageLabels[choiceIndex].setText(PvpMedia.shortName(data));
                }
            });
            clearImage.setOnAction(ev -> {
                choiceImages[choiceIndex] = "";
                choiceImageLabels[choiceIndex].setText("(none)");
            });
        }
        answerButtons[0].setSelected(true);

        List<PvpQuestion> questions = new ArrayList<>();
        ListView<String> questionList = new ListView<>();
        questionList.setPrefHeight(96);
        questionList.setMaxHeight(140);
        questionList.getStyleClass().add("pvp-question-list");

        Label status = new Label(" ");
        status.getStyleClass().add("pvp-status");
        status.setWrapText(true);
        status.setPadding(new Insets(4, 4, 4, 4));

        Runnable clearEditor = () -> {
            questionField.clear();
            questionImage[0] = "";
            questionImageLabel.setText("Question image: (none)");
            for (int i = 0; i < 4; i++) {
                choiceFields[i].clear();
                choiceImages[i] = "";
                choiceImageLabels[i].setText("(none)");
            }
            answerButtons[0].setSelected(true);
        };

        Runnable rebuildList = () -> {
            List<String> rows = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                rows.add((i + 1) + ". " + questions.get(i).summary());
            }
            questionList.getItems().setAll(rows);
        };

        Button addQuestion = UiTheme.compactButton("Add question");
        addQuestion.setOnAction(e -> {
            String text = questionField.getText() == null ? "" : questionField.getText().trim();
            if (text.isEmpty() && !PvpMedia.hasImage(questionImage[0])) {
                status.setText("Enter question text or add a question image.");
                return;
            }
            List<String> choices = new ArrayList<>();
            List<String> images = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                String choice = choiceFields[i].getText() == null ? "" : choiceFields[i].getText().trim();
                String image = choiceImages[i] == null ? "" : choiceImages[i];
                if (choice.isEmpty() && !PvpMedia.hasImage(image)) {
                    status.setText("Choice " + (char) ('A' + i) + " needs text or an image.");
                    return;
                }
                choices.add(choice);
                images.add(image);
            }
            int answer = 0;
            for (int i = 0; i < answerButtons.length; i++) {
                if (answerButtons[i].isSelected()) {
                    answer = i;
                    break;
                }
            }
            PvpQuestion question = new PvpQuestion(text, questionImage[0], choices, images, answer);
            questions.add(question);
            rebuildList.run();
            clearEditor.run();
            status.setText("Question added (" + questions.size() + " total).");
        });

        Button removeQuestion = UiTheme.compactButton("Remove selected");
        removeQuestion.setOnAction(e -> {
            int index = questionList.getSelectionModel().getSelectedIndex();
            if (index < 0) {
                status.setText("Select a question to remove.");
                return;
            }
            questions.remove(index);
            rebuildList.run();
            status.setText("Question removed.");
        });

        Button create = UiTheme.primaryButton("Create Lobby");
        create.setPrefWidth(160);
        create.setOnAction(e -> {
            User user = User.current();
            if (user == null) {
                status.setText("Log in first.");
                return;
            }
            if (questions.isEmpty()) {
                status.setText("Add at least one question.");
                return;
            }
            int max = maxPlayers.getValue();
            int timer = timerSeconds.getValue();
            String result = PvpService.createLobby(
                    user.getId(),
                    user.getUsername(),
                    quizName.getText(),
                    max,
                    timer,
                    questions);
            if (!result.startsWith("OK:")) {
                status.setText(result);
                return;
            }
            String code = result.substring(3);
            try {
                PvpService.Lobby lobby = PvpService.findByCode(code);
                if (lobby == null) {
                    status.setText("Lobby created but could not open it.");
                    return;
                }
                App.showPvpLobby(code);
            } catch (SQLException ex) {
                status.setText("Lobby created (" + code + ") but failed to open: " + ex.getMessage());
            }
        });

        Button back = UiTheme.secondaryButton("Back");
        back.setPrefWidth(120);
        back.setOnAction(e -> App.showPvp());

        Label settingsHeading = fieldLabel("Quiz settings");
        settingsHeading.getStyleClass().add("pvp-section-heading");
        VBox settingsCard = new VBox(10, settingsHeading, settings);
        settingsCard.getStyleClass().addAll("pvp-panel-card", "pvp-host-section");

        Label editorHeading = fieldLabel("Question editor");
        editorHeading.getStyleClass().add("pvp-section-heading");
        form.setSpacing(10);
        VBox editorCard = new VBox(8, editorHeading, form);
        editorCard.getStyleClass().addAll("pvp-panel-card", "pvp-host-section", "pvp-host-editor");

        VBox listBox = new VBox(8, fieldLabel("Your question list"), questionList);
        listBox.getStyleClass().addAll("pvp-panel-card", "pvp-host-section");
        listBox.setFillWidth(true);

        create.setPrefWidth(156);
        back.setPrefWidth(120);
        addQuestion.setMinHeight(40);
        removeQuestion.setMinHeight(40);
        create.setMinHeight(44);
        back.setMinHeight(44);

        HBox footerButtons = new HBox(10, addQuestion, removeQuestion, create, back);
        footerButtons.getStyleClass().addAll("pvp-actions", "pvp-host-footer");
        footerButtons.setAlignment(Pos.CENTER);
        footerButtons.setFillHeight(true);

        VBox scrollBody = new VBox(12, settingsCard, editorCard, listBox);
        scrollBody.getStyleClass().add("pvp-host-scroll-body");
        scrollBody.setFillWidth(true);

        VBox panel = new VBox(10, title, scrollBody, status, footerButtons);
        panel.getStyleClass().addAll("pvp-panel-body", "pvp-host-panel");
        panel.setFillWidth(true);
        panel.setPadding(new Insets(0, 4, 8, 4));

        return SceneFrame.pvpDashboardHubForm(panel, true);
    }

    private static Label fieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("pvp-field-label");
        label.setFont(Font.font("Arial", FontWeight.BOLD, 13));
        return label;
    }

    private static String pickAndEncode(Window owner) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Choose an image");
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.webp"));
        File selected = chooser.showOpenDialog(owner);
        if (selected == null) {
            return null;
        }
        return encodeImageFile(selected.toPath());
    }

    private static String encodeImageFile(Path source) {
        try {
            BufferedImage sourceImage = ImageIO.read(source.toFile());
            if (sourceImage == null) {
                return null;
            }
            BufferedImage scaled = scale(sourceImage, ENCODE_MAX, ENCODE_MAX);
            boolean png = prefersPng(source.getFileName().toString());
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            String mime = png ? "image/png" : "image/jpeg";
            if (!ImageIO.write(scaled, png ? "png" : "jpg", out)) {
                ImageIO.write(scaled, "png", out);
                mime = "image/png";
            }
            String base64 = Base64.getEncoder().encodeToString(out.toByteArray());
            return "data:" + mime + ";base64," + base64;
        } catch (IOException ex) {
            return null;
        }
    }

    private static BufferedImage scale(BufferedImage source, int maxWidth, int maxHeight) {
        double fit = Math.min(
                1.0,
                Math.min(maxWidth / (double) source.getWidth(), maxHeight / (double) source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * fit));
        int height = Math.max(1, (int) Math.round(source.getHeight() * fit));
        if (width == source.getWidth() && height == source.getHeight()) {
            return source;
        }
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, width, height, null);
        g.dispose();
        return scaled;
    }

    private static boolean prefersPng(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        return lower.endsWith(".png") || lower.endsWith(".gif") || lower.endsWith(".webp");
    }
}