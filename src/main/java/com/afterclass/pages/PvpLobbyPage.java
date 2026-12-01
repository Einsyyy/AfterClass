package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.PvpService;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.PvpPlayerBanner;
import com.afterclass.components.SceneFrame;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PvpLobbyPage {

    /** Banner slots around the center lobby card (3×3 grid, center reserved). */
    private static final int[][] BANNER_SLOTS = {
            {0, 0}, {1, 0}, {2, 0},
            {0, 1}, {2, 1},
            {0, 2}, {1, 2}, {2, 2},
    };

    private PvpLobbyPage() {
    }

    /**
     * @param codeOrId lobby code (6 characters) or numeric lobby id as string
     */
    public static Parent create(String codeOrId) {
        int lobbyId = resolveLobbyId(codeOrId);
        if (lobbyId < 0) {
            Label error = UiTheme.subtitle("Lobby not found.");
            Button back = UiTheme.secondaryButton("Back");
            back.setOnAction(e -> App.showPvp());
            VBox box = new VBox(12, error, back);
            box.setAlignment(Pos.CENTER);
            box.setPadding(new Insets(40));
            return SceneFrame.pvpHubWide("PvP", box);
        }

        Label title = UiTheme.title("Lobby");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);
        Label codeCaption = new Label("ROOM CODE");
        codeCaption.getStyleClass().add("pvp-lobby-code-caption");
        codeCaption.setAlignment(Pos.CENTER);
        Label codeLabel = new Label();
        codeLabel.getStyleClass().add("pvp-lobby-code");
        codeLabel.setAlignment(Pos.CENTER);
        Button copyCode = UiTheme.compactButton("Copy Code");
        copyCode.getStyleClass().add("pvp-copy-code-btn");
        HBox codeRow = new HBox(10, copyCode);
        codeRow.setAlignment(Pos.CENTER);
        Label infoLabel = new Label();
        infoLabel.setWrapText(true);
        infoLabel.getStyleClass().add("pvp-muted");
        infoLabel.setAlignment(Pos.CENTER);
        Label statusLabel = new Label(" ");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("pvp-status");
        statusLabel.setAlignment(Pos.CENTER);
        statusLabel.setMaxWidth(300);

        Button startButton = UiTheme.primaryButton("Start Quiz");
        startButton.setVisible(false);
        startButton.setMaxWidth(200);
        startButton.setOnAction(e -> startMatch(lobbyId, statusLabel));

        Button leave = UiTheme.secondaryButton("Leave Lobby");
        leave.setMaxWidth(200);

        HBox actions = new HBox(12, startButton, leave);
        actions.setAlignment(Pos.CENTER);
        actions.getStyleClass().add("pvp-actions");

        copyCode.setOnAction(e -> {
            String code = codeLabel.getText();
            if (code == null || code.isBlank()) {
                return;
            }
            ClipboardContent payload = new ClipboardContent();
            payload.putString(code.trim());
            Clipboard.getSystemClipboard().setContent(payload);
            statusLabel.getStyleClass().remove("pvp-status-error");
            statusLabel.setText("Code copied to clipboard.");
        });

        VBox centerCard = new VBox(10, title, codeCaption, codeLabel, codeRow, infoLabel, statusLabel, actions);
        centerCard.getStyleClass().add("pvp-lobby-center-card");
        centerCard.setAlignment(Pos.TOP_CENTER);
        centerCard.setFillWidth(true);
        centerCard.setMinWidth(280);
        centerCard.setMaxWidth(340);
        startButton.setMinHeight(44);
        startButton.setPrefWidth(220);
        copyCode.setMinHeight(36);

        GridPane bannerGrid = new GridPane();
        bannerGrid.getStyleClass().add("pvp-lobby-banner-grid");
        for (int column = 0; column < 3; column++) {
            javafx.scene.layout.ColumnConstraints col = new javafx.scene.layout.ColumnConstraints();
            col.setPercentWidth(33.34);
            col.setHgrow(Priority.ALWAYS);
            bannerGrid.getColumnConstraints().add(col);
        }
        for (int row = 0; row < 3; row++) {
            javafx.scene.layout.RowConstraints rowConstraints = new javafx.scene.layout.RowConstraints();
            rowConstraints.setVgrow(Priority.SOMETIMES);
            rowConstraints.setMinHeight(80);
            rowConstraints.setPrefHeight(82);
            bannerGrid.getRowConstraints().add(rowConstraints);
        }
        StackPane.setAlignment(centerCard, Pos.CENTER);
        StackPane arena = new StackPane(bannerGrid, centerCard);
        arena.getStyleClass().add("pvp-lobby-arena");
        VBox.setVgrow(arena, Priority.ALWAYS);

        VBox rootContent = new VBox(arena);
        rootContent.setAlignment(Pos.CENTER);
        rootContent.setPadding(new Insets(8, 24, 16, 24));
        VBox.setVgrow(arena, Priority.ALWAYS);

        final Map<Integer, PvpPlayerBanner> banners = new LinkedHashMap<>();

        final boolean[] leaving = {false};
        Timeline[] pollHolder = new Timeline[1];
        pollHolder[0] = new Timeline(new KeyFrame(Duration.seconds(1), e -> refresh(
                lobbyId,
                leaving,
                codeLabel,
                infoLabel,
                statusLabel,
                bannerGrid,
                banners,
                startButton,
                pollHolder[0])));

        leave.setOnAction(e -> leaveLobby(lobbyId, leaving, pollHolder[0]));

        Parent root = SceneFrame.pvpArena(rootContent);
        root.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene == null && pollHolder[0] != null) {
                pollHolder[0].stop();
            }
        });
        pollHolder[0].play();
        refresh(lobbyId, leaving, codeLabel, infoLabel, statusLabel, bannerGrid, banners, startButton, pollHolder[0]);
        return root;
    }

    static int resolveLobbyId(String codeOrId) {
        if (codeOrId == null || codeOrId.isBlank()) {
            return -1;
        }
        String trimmed = codeOrId.trim();
        try {
            int id = Integer.parseInt(trimmed);
            try {
                if (PvpService.findById(id) != null) {
                    return id;
                }
            } catch (SQLException ignored) {
                // fall through to code lookup
            }
        } catch (NumberFormatException ignored) {
            // not numeric
        }
        try {
            PvpService.Lobby lobby = PvpService.findByCode(trimmed);
            return lobby == null ? -1 : lobby.id();
        } catch (SQLException ex) {
            return -1;
        }
    }

    private static void refresh(
            int lobbyId,
            boolean[] leaving,
            Label codeLabel,
            Label infoLabel,
            Label statusLabel,
            GridPane bannerGrid,
            Map<Integer, PvpPlayerBanner> banners,
            Button startButton,
            Timeline poll) {
        if (leaving[0]) {
            return;
        }
        User user = User.current();
        try {
            PvpService.Lobby lobby = PvpService.findById(lobbyId);
            if (lobby == null) {
                poll.stop();
                statusLabel.setText("Lobby closed.");
                Platform.runLater(() -> App.showPvp());
                return;
            }
            codeLabel.setText(lobby.code());
            infoLabel.setText(
                    lobby.quizName()
                            + "  ·  "
                            + lobby.questionTimerSeconds()
                            + "s per question  ·  "
                            + lobby.maxPlayers()
                            + " seats (includes host)  ·  "
                            + lobby.questions().size()
                            + " questions");

            boolean isHost = user != null && user.getId() == lobby.hostUserId();
            startButton.setVisible(isHost);
            boolean canStart = isHost && PvpService.STATUS_LOBBY.equals(lobby.status());
            startButton.setDisable(!canStart);

            List<PvpService.Player> players = PvpService.players(lobbyId);
            syncBanners(bannerGrid, banners, players, lobby.hostUserId());

            int contestants = 0;
            for (PvpService.Player player : players) {
                if (player.userId() != lobby.hostUserId()) {
                    contestants++;
                }
            }
            if (isHost && !canStart) {
                if (contestants < 1) {
                    statusLabel.setText("Waiting for at least 1 contestant to join…  ·  "
                            + players.size() + " / " + lobby.maxPlayers() + " in room");
                } else {
                    statusLabel.setText(contestants + " contestant(s)  ·  "
                            + players.size() + " / " + lobby.maxPlayers() + " in room");
                }
            } else {
                statusLabel.setText(contestants + " contestant(s)  ·  "
                        + players.size() + " / " + lobby.maxPlayers() + " in room");
            }

            if (PvpService.STATUS_PLAYING.equals(lobby.status())) {
                poll.stop();
                Platform.runLater(() -> App.showPvpPlay(lobby.code()));
            } else if (PvpService.STATUS_FINISHED.equals(lobby.status())) {
                poll.stop();
                Platform.runLater(() -> App.showPvpPlay(lobby.code()));
            }
        } catch (SQLException ex) {
            statusLabel.setText(Database.explain(ex));
        }
    }

    private static void syncBanners(
            GridPane bannerGrid,
            Map<Integer, PvpPlayerBanner> banners,
            List<PvpService.Player> players,
            int hostUserId) {
        bannerGrid.getChildren().clear();
        for (int slotIndex = 0; slotIndex < BANNER_SLOTS.length; slotIndex++) {
            int[] slot = BANNER_SLOTS[slotIndex];
            if (slotIndex < players.size()) {
                PvpService.Player player = players.get(slotIndex);
                PvpPlayerBanner banner = banners.get(player.userId());
                if (banner == null) {
                    banner = new PvpPlayerBanner(player.userId(), player.username());
                    banners.put(player.userId(), banner);
                } else {
                    banner.update(player.userId(), player.username());
                }
                banner.setHostBadge(player.userId() == hostUserId);
                bannerGrid.add(banner, slot[0], slot[1]);
                GridPane.setHgrow(banner, Priority.ALWAYS);
            } else {
                Label empty = new Label("Open seat");
                empty.getStyleClass().add("pvp-empty-slot");
                empty.setMaxWidth(Double.MAX_VALUE);
                bannerGrid.add(empty, slot[0], slot[1]);
                GridPane.setHgrow(empty, Priority.ALWAYS);
            }
        }
        List<Integer> active = new ArrayList<>();
        for (PvpService.Player player : players) {
            active.add(player.userId());
        }
        List<Integer> removed = new ArrayList<>();
        for (Integer userId : banners.keySet()) {
            if (!active.contains(userId)) {
                removed.add(userId);
            }
        }
        for (Integer userId : removed) {
            banners.remove(userId);
        }
    }

    private static void startMatch(int lobbyId, Label statusLabel) {
        User user = User.current();
        if (user == null) {
            statusLabel.setText("Log in first.");
            return;
        }
        String result = PvpService.startMatch(lobbyId, user.getId());
        if (!"OK".equals(result)) {
            statusLabel.setText(result);
        }
    }

    private static void leaveLobby(int lobbyId, boolean[] leaving, Timeline poll) {
        User user = User.current();
        leaving[0] = true;
        poll.stop();
        if (user != null) {
            PvpService.leaveLobby(lobbyId, user.getId());
        }
        App.showPvp();
    }
}