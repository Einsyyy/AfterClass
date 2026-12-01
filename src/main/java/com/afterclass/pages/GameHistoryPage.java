package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.CampaignProgress;
import com.afterclass.Database;
import com.afterclass.PvpHistory;
import com.afterclass.QuestionBank;
import com.afterclass.SoloHistory;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

public final class GameHistoryPage {

    private GameHistoryPage() {
    }

    private static Parent cachedRoot;

    public static Parent getOrCreate() {
        return create();
    }

    public static void clearCache() {
        cachedRoot = null;
    }

    public static Parent create() {
        if (cachedRoot != null) {
            return cachedRoot;
        }

        Label title = UiTheme.title("Game History");

        TabPane tabs = new TabPane(
                new Tab("Campaign", buildCampaignTab()),
                new Tab("Solo", buildSoloTab()),
                new Tab("PVP", buildPvpTab())
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        tabs.getStyleClass().add("history-tabs");
        VBox.setVgrow(tabs, Priority.ALWAYS);

        Button back = UiTheme.secondaryButton("Back to Dashboard");
        back.setOnAction(e -> App.showDashboard());
        VBox south = new VBox(back);
        south.setAlignment(Pos.CENTER);
        south.setPadding(new Insets(8, 12, 16, 12));

        VBox header = new VBox(title);
        header.setAlignment(Pos.CENTER);
        header.setPadding(new Insets(16, 12, 8, 12));

        BorderPane content = new BorderPane();
        content.setTop(header);
        content.setCenter(tabs);
        content.setBottom(south);
        return SceneFrame.hubWide("History", content);
    }

    private static Parent buildCampaignTab() {
        User user = User.current();
        if (user == null) {
            return messagePanel("Log in to see campaign history.");
        }
        try {
            Map<String, List<CampaignProgress.CorrectAnswer>> history =
                    CampaignProgress.historyBySubject(user.getId());
            TabPane subjects = new TabPane();
            subjects.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
            for (QuestionBank.Subject subject : QuestionBank.Subject.concrete()) {
                List<CampaignProgress.CorrectAnswer> answers =
                        history.getOrDefault(subject.getLabel(), List.of());
                subjects.getTabs().add(new Tab(subject.getLabel(), campaignSubjectPanel(answers)));
            }
            BorderPane panel = new BorderPane(subjects);
            return panel;
        } catch (SQLException ex) {
            UiTheme.error("History error", Database.explain(ex));
            return messagePanel(Database.explain(ex));
        }
    }

    private static Parent campaignSubjectPanel(List<CampaignProgress.CorrectAnswer> answers) {
        if (answers.isEmpty()) {
            ListView<String> list = new ListView<>();
            list.getItems().add("No correctly answered questions yet for this subject.");
            list.setDisable(true);
            return new BorderPane(new ScrollPane(list));
        }
        ListView<String> list = new ListView<>();
        for (CampaignProgress.CorrectAnswer answer : answers) {
            String preview = answer.questionText();
            if (preview.length() > 80) {
                preview = preview.substring(0, 77) + "...";
            }
            list.getItems().add(preview + "  (+" + answer.pointsAwarded() + " pts)");
        }
        Label hint = new Label("Select a question, then View details (or double-click).");
        hint.setPadding(new Insets(4, 8, 4, 8));
        hint.setStyle("-fx-text-fill: #5A4545;");

        Button view = UiTheme.compactButton("View details");
        view.setOnAction(e -> {
            int index = list.getSelectionModel().getSelectedIndex();
            if (index < 0 || index >= answers.size()) {
                UiTheme.alert("History", "Select a question first.");
                return;
            }
            showCampaignDetail(answers.get(index));
        });

        list.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() >= 2) {
                int index = list.getSelectionModel().getSelectedIndex();
                if (index >= 0 && index < answers.size()) {
                    showCampaignDetail(answers.get(index));
                }
            }
        });

        VBox south = new VBox(view);
        south.setAlignment(Pos.CENTER);

        BorderPane panel = new BorderPane();
        panel.setTop(hint);
        panel.setCenter(list);
        panel.setBottom(south);
        return panel;
    }

    private static void showCampaignDetail(CampaignProgress.CorrectAnswer answer) {
        StringBuilder text = new StringBuilder();
        text.append("Question:\n").append(answer.questionText()).append("\n\n");
        text.append("Correct answer:\n").append(answer.correctAnswer()).append("\n\n");
        text.append("Result: Correct (+").append(answer.pointsAwarded()).append(" points)\n");
        text.append("Difficulty: ").append(answer.difficulty()).append('\n');
        showDetailDialog("Campaign question", text.toString());
    }

    private static Parent buildSoloTab() {
        User user = User.current();
        if (user == null) {
            return messagePanel("Log in to see solo history.");
        }
        try {
            List<SoloHistory.PlayRecord> records = SoloHistory.listFor(user.getId());
            if (records.isEmpty()) {
                return messagePanel("No solo quizzes played yet.");
            }
            ListView<String> model = new ListView<>();
            for (SoloHistory.PlayRecord record : records) {
                model.getItems().add(record.quizName()
                        + "  —  " + record.score() + "/" + record.total()
                        + "  —  " + SoloHistory.formatPlayedAt(record.playedAt()));
            }
            return clickableListPanel(
                    model,
                    "Select a quiz, then View details (or double-click).",
                    index -> showSoloDetail(records.get(index)),
                    records.size()
            );
        } catch (SQLException ex) {
            UiTheme.error("History error", Database.explain(ex));
            return messagePanel(Database.explain(ex));
        }
    }

    private static void showSoloDetail(SoloHistory.PlayRecord record) {
        StringBuilder text = new StringBuilder();
        text.append(record.quizName()).append('\n');
        text.append("Score: ").append(record.score()).append(" / ").append(record.total()).append('\n');
        text.append("Played: ").append(SoloHistory.formatPlayedAt(record.playedAt())).append("\n\n");
        if (record.answers().isEmpty()) {
            text.append("No question details saved for this play.\n");
        } else {
            int n = 1;
            for (SoloHistory.AnsweredItem item : record.answers()) {
                text.append("Q").append(n++).append(". ").append(item.questionText()).append('\n');
                text.append("   Your answer: ").append(blankAsNone(item.userAnswer())).append('\n');
                text.append("   Correct answer: ").append(blankAsNone(item.correctAnswer())).append('\n');
                text.append("   Result: ").append(item.correct() ? "Correct" : "Wrong").append("\n\n");
            }
        }
        showDetailDialog("Solo — " + record.quizName(), text.toString());
    }

    private static Parent buildPvpTab() {
        TabPane tabs = new TabPane(
                new Tab("Created", buildPvpCreatedTab()),
                new Tab("Played", buildPvpPlayedTab())
        );
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        return new BorderPane(tabs);
    }

    private static Parent buildPvpCreatedTab() {
        User user = User.current();
        if (user == null) {
            return messagePanel("Log in to see PVP history.");
        }
        try {
            List<PvpHistory.CreatedRecord> records = PvpHistory.listCreated(user.getId());
            if (records.isEmpty()) {
                return messagePanel("No lobbies created yet.");
            }
            ListView<String> model = new ListView<>();
            for (PvpHistory.CreatedRecord record : records) {
                model.getItems().add(record.quizName()
                        + "  —  " + formatTop3(record.top3())
                        + "  —  " + PvpHistory.formatPlayedAt(record.createdAt()));
            }
            return clickableListPanel(
                    model,
                    "Select a lobby you created, then View details (or double-click).",
                    index -> showPvpCreatedDetail(records.get(index)),
                    records.size()
            );
        } catch (SQLException ex) {
            UiTheme.error("History error", Database.explain(ex));
            return messagePanel(Database.explain(ex));
        }
    }

    private static Parent buildPvpPlayedTab() {
        User user = User.current();
        if (user == null) {
            return messagePanel("Log in to see PVP history.");
        }
        try {
            List<PvpHistory.PlayRecord> records = PvpHistory.listPlayed(user.getId());
            if (records.isEmpty()) {
                return messagePanel("No PVP quizzes played yet.");
            }
            ListView<String> model = new ListView<>();
            for (PvpHistory.PlayRecord record : records) {
                model.getItems().add(record.quizName()
                        + "  —  " + record.score() + " pts"
                        + "  —  " + PvpHistory.placementLabel(record.placement())
                        + "/" + record.playerCount()
                        + "  —  " + PvpHistory.formatPlayedAt(record.playedAt()));
            }
            return clickableListPanel(
                    model,
                    "Select a match you played, then View details (or double-click).",
                    index -> showPvpPlayedDetail(records.get(index)),
                    records.size()
            );
        } catch (SQLException ex) {
            UiTheme.error("History error", Database.explain(ex));
            return messagePanel(Database.explain(ex));
        }
    }

    private static void showPvpCreatedDetail(PvpHistory.CreatedRecord record) {
        StringBuilder text = new StringBuilder();
        text.append(record.quizName()).append('\n');
        text.append("Created: ").append(PvpHistory.formatPlayedAt(record.createdAt())).append('\n');
        text.append("Top 3: ").append(formatTop3(record.top3())).append("\n\n");
        text.append("Questions (host spectated — no personal answers):\n\n");
        if (record.questions().isEmpty()) {
            text.append("No question details saved.\n");
        } else {
            int n = 1;
            for (PvpHistory.AnsweredItem item : record.questions()) {
                text.append("Q").append(n++).append(". ").append(item.questionText()).append('\n');
                text.append("   Correct answer: ").append(blankAsNone(item.correctAnswer())).append("\n\n");
            }
        }
        showDetailDialog("PVP Created — " + record.quizName(), text.toString());
    }

    private static void showPvpPlayedDetail(PvpHistory.PlayRecord record) {
        StringBuilder text = new StringBuilder();
        text.append(record.quizName()).append('\n');
        text.append("Score: ").append(record.score()).append(" pts\n");
        text.append("Place: ")
                .append(PvpHistory.placementLabel(record.placement()))
                .append(" / ")
                .append(record.playerCount())
                .append('\n');
        text.append("Played: ").append(PvpHistory.formatPlayedAt(record.playedAt())).append("\n\n");
        if (record.answers().isEmpty()) {
            text.append("No question details saved for this match.\n");
        } else {
            int n = 1;
            for (PvpHistory.AnsweredItem item : record.answers()) {
                text.append("Q").append(n++).append(". ").append(item.questionText()).append('\n');
                text.append("   Your answer: ").append(blankAsNone(item.userAnswer())).append('\n');
                text.append("   Correct answer: ").append(blankAsNone(item.correctAnswer())).append('\n');
                text.append("   Result: ").append(item.correct() ? "Correct" : "Wrong").append("\n\n");
            }
        }
        showDetailDialog("PVP Played — " + record.quizName(), text.toString());
    }

    private static Parent clickableListPanel(
            ListView<String> list,
            String hintText,
            IntConsumer onOpen,
            int size
    ) {
        Label hint = new Label(hintText);
        hint.setPadding(new Insets(4, 8, 4, 8));
        hint.setStyle("-fx-text-fill: #5A4545;");

        Button view = UiTheme.compactButton("View details");
        view.setOnAction(e -> {
            int index = list.getSelectionModel().getSelectedIndex();
            if (index < 0 || index >= size) {
                UiTheme.alert("History", "Select an entry first.");
                return;
            }
            onOpen.accept(index);
        });

        list.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() >= 2) {
                int index = list.getSelectionModel().getSelectedIndex();
                if (index >= 0 && index < size) {
                    onOpen.accept(index);
                }
            }
        });

        VBox south = new VBox(view);
        south.setAlignment(Pos.CENTER);

        BorderPane panel = new BorderPane();
        panel.setTop(hint);
        panel.setCenter(list);
        panel.setBottom(south);
        return panel;
    }

    private static void showDetailDialog(String title, String body) {
        Alert alert = new Alert(Alert.AlertType.NONE);
        alert.setTitle(title);
        alert.initModality(Modality.APPLICATION_MODAL);

        TextArea area = new TextArea(body);
        area.setEditable(false);
        area.setWrapText(true);
        area.setPrefRowCount(20);
        area.setPrefColumnCount(60);

        ScrollPane scroll = new ScrollPane(area);
        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(400);

        alert.getDialogPane().setContent(scroll);
        alert.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        alert.showAndWait();
    }

    private static Parent messagePanel(String message) {
        Label label = new Label(message);
        BorderPane panel = new BorderPane(label);
        BorderPane.setAlignment(label, Pos.CENTER);
        return panel;
    }

    private static String formatTop3(List<PvpHistory.TopEntry> top3) {
        if (top3 == null || top3.isEmpty()) {
            return "(no scores)";
        }
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < top3.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            PvpHistory.TopEntry entry = top3.get(i);
            text.append(PvpHistory.placementLabel(i + 1))
                    .append(' ')
                    .append(entry.username())
                    .append(' ')
                    .append(entry.points())
                    .append("pts");
        }
        return text.toString();
    }

    private static String blankAsNone(String value) {
        return value == null || value.isBlank() ? "(none)" : value;
    }
}