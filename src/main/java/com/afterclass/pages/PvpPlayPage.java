package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.PvpHistory;
import com.afterclass.PvpMedia;
import com.afterclass.PvpQuestion;
import com.afterclass.PvpService;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.util.Duration;

import java.io.ByteArrayInputStream;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public final class PvpPlayPage {

    private PvpPlayPage() {
    }

    public static Parent create(String codeOrId) {
        int lobbyId = PvpLobbyPage.resolveLobbyId(codeOrId);
        if (lobbyId < 0) {
            Label error = UiTheme.subtitle("Lobby not found.");
            VBox box = new VBox(error);
            box.setAlignment(Pos.CENTER);
            box.setPadding(new Insets(40));
            return SceneFrame.pvpHubWide("PvP", box);
        }

        PlayState state = new PlayState(lobbyId);

        Label waitTitle = new Label("Waiting for all players to load…");
        waitTitle.setFont(Font.font("Arial", FontWeight.BOLD, 20));
        ListView<String> readyList = new ListView<>();
        readyList.setPrefHeight(200);
        Label waitCount = new Label();
        waitCount.setWrapText(true);
        Button leaveWait = UiTheme.secondaryButton("Leave lobby");
        leaveWait.setPrefWidth(200);
        VBox waitPanel = new VBox(8, waitTitle, readyList, waitCount, leaveWait);
        waitPanel.setAlignment(Pos.TOP_CENTER);
        waitPanel.setPadding(new Insets(12, 24, 24, 24));

        Label progress = new Label();
        progress.setWrapText(true);
        Label timerLabel = new Label();
        timerLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        Label prompt = new Label();
        prompt.setWrapText(true);
        prompt.setMaxWidth(520);
        prompt.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        ImageView questionImageView = new ImageView();
        questionImageView.setPreserveRatio(true);
        questionImageView.setFitWidth(360);
        questionImageView.setFitHeight(180);

        Label feedback = new Label(" ");
        feedback.setWrapText(true);

        Button[] choiceButtons = new Button[4];
        for (int i = 0; i < 4; i++) {
            choiceButtons[i] = new Button();
            choiceButtons[i].setWrapText(true);
            choiceButtons[i].setPrefSize(200, 90);
            choiceButtons[i].setStyle(
                    "-fx-background-color: white;"
                            + "-fx-border-color: " + UiTheme.MAROON + ";"
                            + "-fx-border-radius: 8;"
                            + "-fx-background-radius: 8;"
                            + "-fx-cursor: hand;"
            );
            final int choiceIndex = i;
            choiceButtons[i].setOnAction(e -> state.pick(choiceIndex, choiceButtons, feedback));
        }

        GridPane choices = new GridPane();
        choices.setHgap(10);
        choices.setVgap(10);
        choices.setPadding(new Insets(8, 24, 8, 24));
        choices.add(choiceButtons[0], 0, 0);
        choices.add(choiceButtons[1], 1, 0);
        choices.add(choiceButtons[2], 0, 1);
        choices.add(choiceButtons[3], 1, 1);

        Button leavePlay = UiTheme.secondaryButton("Leave lobby");
        leavePlay.setPrefWidth(180);
        HBox leaveRow = new HBox(leavePlay);
        leaveRow.setAlignment(Pos.CENTER);
        leaveRow.setPadding(new Insets(4, 0, 0, 0));

        VBox playSouth = new VBox(8, feedback, choices, leaveRow);

        TextArea spectatorBoard = new TextArea();
        spectatorBoard.setEditable(false);
        spectatorBoard.setWrapText(true);
        spectatorBoard.setPrefRowCount(8);
        Button leaveSpectate = UiTheme.secondaryButton("Leave lobby");
        leaveSpectate.setPrefWidth(180);
        HBox leaveSpectateRow = new HBox(leaveSpectate);
        leaveSpectateRow.setAlignment(Pos.CENTER);
        VBox spectateSouth = new VBox(8, spectatorBoard, leaveSpectateRow);
        spectateSouth.setPadding(new Insets(8, 12, 8, 12));

        StackPane southStack = new StackPane(playSouth, spectateSouth);
        playSouth.setVisible(true);
        spectateSouth.setVisible(false);
        spectateSouth.setManaged(false);

        VBox questionBox = new VBox(8, prompt, questionImageView);
        questionBox.setAlignment(Pos.TOP_CENTER);
        questionBox.setPadding(new Insets(8, 16, 8, 16));

        VBox north = new VBox(4, progress, timerLabel);
        north.setPadding(new Insets(12, 12, 8, 12));
        north.setAlignment(Pos.CENTER);

        BorderPane gamePanel = new BorderPane();
        gamePanel.setTop(north);
        gamePanel.setCenter(questionBox);
        gamePanel.setBottom(southStack);

        StackPane rootStack = new StackPane(waitPanel, gamePanel);
        gamePanel.setVisible(false);
        gamePanel.setManaged(false);

        state.wireUi(
                waitTitle,
                readyList,
                waitCount,
                progress,
                timerLabel,
                prompt,
                questionImageView,
                choiceButtons,
                feedback,
                spectatorBoard,
                playSouth,
                spectateSouth,
                rootStack,
                gamePanel);

        Timeline poll = new Timeline(new KeyFrame(Duration.millis(400), e -> state.tick()));
        Runnable leaveMatch = () -> {
            poll.stop();
            state.leaveMatch();
        };
        leaveWait.setOnAction(e -> leaveMatch.run());
        leavePlay.setOnAction(e -> leaveMatch.run());
        leaveSpectate.setOnAction(e -> leaveMatch.run());

        Parent root = SceneFrame.pvpHubWide("PvP", rootStack);
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null) {
                poll.stop();
            }
        });
        poll.play();
        state.tick();
        return root;
    }

    private static Image loadFxImage(String data) {
        if (!PvpMedia.hasImage(data)) {
            return null;
        }
        int comma = data.indexOf(',');
        if (comma < 0 || comma + 1 >= data.length()) {
            return null;
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(data.substring(comma + 1));
            return new Image(new ByteArrayInputStream(bytes));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private static final class PlayState {
        private final int lobbyId;
        private int shownQuestionIndex = -1;
        private boolean answered;
        private boolean finishedUi;
        private boolean hostMode;
        private boolean questionContentLoaded;

        private Label waitTitle;
        private ListView<String> readyList;
        private Label waitCount;
        private Label progress;
        private Label timerLabel;
        private Label prompt;
        private ImageView questionImageView;
        private Button[] choiceButtons;
        private Label feedback;
        private TextArea spectatorBoard;
        private VBox playSouth;
        private VBox spectateSouth;
        private StackPane rootStack;
        private BorderPane gamePanel;

        PlayState(int lobbyId) {
            this.lobbyId = lobbyId;
        }

        void wireUi(
                Label waitTitle,
                ListView<String> readyList,
                Label waitCount,
                Label progress,
                Label timerLabel,
                Label prompt,
                ImageView questionImageView,
                Button[] choiceButtons,
                Label feedback,
                TextArea spectatorBoard,
                VBox playSouth,
                VBox spectateSouth,
                StackPane rootStack,
                BorderPane gamePanel) {
            this.waitTitle = waitTitle;
            this.readyList = readyList;
            this.waitCount = waitCount;
            this.progress = progress;
            this.timerLabel = timerLabel;
            this.prompt = prompt;
            this.questionImageView = questionImageView;
            this.choiceButtons = choiceButtons;
            this.feedback = feedback;
            this.spectatorBoard = spectatorBoard;
            this.playSouth = playSouth;
            this.spectateSouth = spectateSouth;
            this.rootStack = rootStack;
            this.gamePanel = gamePanel;
        }

        void tick() {
            if (finishedUi) {
                return;
            }
            User user = User.current();
            try {
                PvpService.Lobby lobby = PvpService.findById(lobbyId);
                if (lobby == null) {
                    finishToHome("Lobby closed.");
                    return;
                }
                hostMode = user != null && user.getId() == lobby.hostUserId();
                boolean spectate = hostMode;
                playSouth.setVisible(!spectate);
                playSouth.setManaged(!spectate);
                spectateSouth.setVisible(spectate);
                spectateSouth.setManaged(spectate);

                if (PvpService.STATUS_FINISHED.equals(lobby.status())) {
                    showResults(lobby);
                    return;
                }
                if (!PvpService.STATUS_PLAYING.equals(lobby.status())) {
                    return;
                }

                int index = lobby.currentQuestionIndex();
                if (index != shownQuestionIndex) {
                    shownQuestionIndex = index;
                    answered = false;
                    questionContentLoaded = false;
                    showWaitPanel();
                }

                if (user != null) {
                    PvpService.markReady(lobbyId, user.getId(), index);
                }
                PvpService.tryBeginQuestion(lobbyId);
                lobby = PvpService.findById(lobbyId);
                if (lobby == null) {
                    finishToHome("Lobby closed.");
                    return;
                }

                if (lobby.questionStartedAt() == null) {
                    refreshWaiting(lobby);
                    showWaitPanel();
                    return;
                }

                if (!questionContentLoaded) {
                    loadQuestionContent(lobby);
                    questionContentLoaded = true;
                }
                showGamePanel();

                PvpService.tryAdvance(lobbyId);
                lobby = PvpService.findById(lobbyId);
                if (lobby == null) {
                    finishToHome("Lobby closed.");
                    return;
                }
                if (PvpService.STATUS_FINISHED.equals(lobby.status())) {
                    showResults(lobby);
                    return;
                }
                if (lobby.currentQuestionIndex() != shownQuestionIndex) {
                    shownQuestionIndex = -1;
                    return;
                }

                updateTimer(lobby);
                if (hostMode) {
                    refreshSpectatorBoard(lobby);
                } else if (user != null && !answered) {
                    answered = PvpService.hasAnswered(lobbyId, index, user.getId());
                    if (answered) {
                        setChoicesEnabled(false);
                        feedback.setText("Answer locked in. Waiting for others…");
                    }
                }
            } catch (SQLException ex) {
                String msg = Database.explain(ex);
                feedback.setText(msg);
                waitCount.setText(msg);
            }
        }

        private void showWaitPanel() {
            gamePanel.setVisible(false);
            gamePanel.setManaged(false);
            javafx.scene.Node wait = rootStack.getChildren().get(0);
            wait.setVisible(true);
            wait.setManaged(true);
        }

        private void showGamePanel() {
            javafx.scene.Node wait = rootStack.getChildren().get(0);
            wait.setVisible(false);
            wait.setManaged(false);
            gamePanel.setVisible(true);
            gamePanel.setManaged(true);
        }

        private void refreshWaiting(PvpService.Lobby lobby) throws SQLException {
            waitTitle.setText("Waiting for all players to load…");
            PvpService.ReadyStatus status = PvpService.readyStatus(lobbyId, lobby.currentQuestionIndex());
            List<String> rows = new ArrayList<>();
            for (PvpService.ReadyMember member : status.members()) {
                rows.add((member.ready() ? "✓ " : "… ") + member.username()
                        + (member.ready() ? "  (ready)" : "  (loading)"));
            }
            readyList.getItems().setAll(rows);
            waitCount.setText(status.readyCount() + " / " + status.totalCount()
                    + " ready  ·  quiz starts when everyone is in");
        }

        private void loadQuestionContent(PvpService.Lobby lobby) {
            List<PvpQuestion> questions = lobby.questions();
            if (shownQuestionIndex < 0 || shownQuestionIndex >= questions.size()) {
                return;
            }
            PvpQuestion question = questions.get(shownQuestionIndex);
            String role = hostMode ? " (spectating)" : "";
            progress.setText("Question " + (shownQuestionIndex + 1) + " / " + questions.size()
                    + "  —  " + lobby.quizName() + role);
            prompt.setText(question.question());
            Image qImg = loadFxImage(question.questionImage());
            questionImageView.setImage(qImg);
            questionImageView.setVisible(qImg != null);
            List<String> choices = question.choices();
            for (int i = 0; i < 4; i++) {
                String text = choices.get(i);
                choiceButtons[i].setText(text == null ? "" : text);
                Image cImg = loadFxImage(question.choiceImage(i));
                if (cImg != null) {
                    ImageView graphic = new ImageView(cImg);
                    graphic.setFitWidth(96);
                    graphic.setFitHeight(64);
                    graphic.setPreserveRatio(true);
                    choiceButtons[i].setGraphic(graphic);
                } else {
                    choiceButtons[i].setGraphic(null);
                }
            }
            if (hostMode) {
                setChoicesEnabled(false);
                try {
                    refreshSpectatorBoard(lobby);
                } catch (SQLException ex) {
                    spectatorBoard.setText(Database.explain(ex));
                }
            } else {
                setChoicesEnabled(true);
                feedback.setText("Pick an answer. First correct: 5 pts, then 4, 3, others 1.");
            }
        }

        private void refreshSpectatorBoard(PvpService.Lobby lobby) throws SQLException {
            List<PvpService.SpectatorAnswer> rows =
                    PvpService.spectatorAnswers(lobbyId, lobby.currentQuestionIndex());
            StringBuilder text = new StringBuilder();
            text.append("Host view — you cannot answer or earn points.\n\n");
            if (rows.isEmpty()) {
                text.append("No contestants in this lobby.\n");
            } else {
                for (PvpService.SpectatorAnswer row : rows) {
                    text.append(row.username()).append(": ");
                    if (!row.answered()) {
                        text.append("waiting…\n");
                        continue;
                    }
                    String choice = row.choiceText().isBlank()
                            ? ("Choice " + (char) ('A' + row.choiceIndex()))
                            : row.choiceText();
                    text.append(choice);
                    if (row.correct()) {
                        text.append("  ✓ correct  (+").append(row.pointsAwarded()).append(" pts)");
                    } else {
                        text.append("  ✗ wrong");
                    }
                    text.append('\n');
                }
            }
            spectatorBoard.setText(text.toString());
        }

        private void updateTimer(PvpService.Lobby lobby) {
            if (lobby.questionStartedAt() == null) {
                timerLabel.setText("Waiting…");
                return;
            }
            long elapsed = System.currentTimeMillis() - lobby.questionStartedAt().getTime();
            long remaining = Math.max(0, lobby.questionTimerSeconds() * 1000L - elapsed);
            timerLabel.setText("Time left: " + ((remaining + 999) / 1000) + "s");
            if (remaining == 0) {
                PvpService.tryAdvance(lobbyId);
            }
        }

        void pick(int choiceIndex, Button[] buttons, Label feedbackLabel) {
            if (answered || hostMode) {
                return;
            }
            User user = User.current();
            if (user == null || shownQuestionIndex < 0) {
                return;
            }
            String message = PvpService.submitAnswer(lobbyId, user.getId(), shownQuestionIndex, choiceIndex);
            answered = true;
            for (Button button : buttons) {
                button.setDisable(true);
            }
            feedbackLabel.setText(message);
        }

        private void setChoicesEnabled(boolean enabled) {
            for (Button button : choiceButtons) {
                button.setDisable(!enabled);
            }
        }

        private void showResults(PvpService.Lobby lobby) {
            finishedUi = true;
            try {
                List<PvpService.Player> top = PvpService.topPlayers(lobbyId, 3);
                StringBuilder text = new StringBuilder();
                text.append("Quiz finished: ").append(lobby.quizName()).append("\n\n");
                if (hostMode) {
                    text.append("You hosted this match (no points).\n\n");
                }
                text.append("Top 3:\n");
                for (int i = 0; i < top.size(); i++) {
                    PvpService.Player player = top.get(i);
                    text.append(PvpHistory.placementLabel(i + 1))
                            .append("  ")
                            .append(player.username())
                            .append("  —  ")
                            .append(player.totalPoints())
                            .append(" pts\n");
                }
                if (top.isEmpty()) {
                    text.append("No contestants.\n");
                }
                UiTheme.alert("PVP Results", text.toString());
            } catch (SQLException ex) {
                UiTheme.error("PVP Results", Database.explain(ex));
            }
            App.showDashboard();
        }

        private void finishToHome(String message) {
            finishedUi = true;
            UiTheme.alert("PVP", message);
            App.showDashboard();
        }

        private void leaveMatch() {
            if (finishedUi) {
                return;
            }
            finishedUi = true;
            User user = User.current();
            if (user != null) {
                String message = PvpService.leaveLobby(lobbyId, user.getId());
                if (message != null && !message.isBlank()) {
                    UiTheme.alert("Leave lobby", message);
                }
            }
            App.showPvp();
        }
    }
}