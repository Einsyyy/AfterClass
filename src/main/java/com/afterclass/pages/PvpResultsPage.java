package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.Database;
import com.afterclass.PvpHistory;
import com.afterclass.PvpService;
import com.afterclass.UiTheme;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.sql.SQLException;
import java.util.List;

/** In-app match results (podium + full standings). No service logic. */
public final class PvpResultsPage {

    private PvpResultsPage() {
    }

    public static Parent build(int lobbyId, boolean hostMode) {
        Label title = UiTheme.title("Match complete");
        Label subtitle = new Label();
        subtitle.getStyleClass().add("pvp-muted");
        subtitle.setWrapText(true);

        HBox podium = new HBox(12);
        podium.setAlignment(Pos.BOTTOM_CENTER);
        podium.getStyleClass().add("pvp-podium-row");

        VBox standings = new VBox(6);
        standings.getStyleClass().add("pvp-standings-list");

        Label error = new Label(" ");
        error.getStyleClass().add("pvp-status-error");
        error.setWrapText(true);
        error.setManaged(false);
        error.setVisible(false);

        Button dashboard = UiTheme.primaryButton("Return to Dashboard");
        dashboard.setOnAction(e -> App.showDashboard());
        Button pvp = UiTheme.secondaryButton("PVP Home");
        pvp.setOnAction(e -> App.showPvp());
        dashboard.setPrefWidth(200);
        pvp.setPrefWidth(160);
        HBox actions = new HBox(12, dashboard, pvp);
        actions.setAlignment(Pos.CENTER);
        actions.getStyleClass().add("pvp-result-actions");

        VBox body = new VBox(14, title, subtitle, podium, standings, error, actions);
        body.getStyleClass().addAll("pvp-panel-body", "pvp-result-card");
        body.setAlignment(Pos.TOP_CENTER);
        body.setFillWidth(true);
        body.setMaxWidth(560);

        ScrollPane scroll = new ScrollPane(body);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().addAll("customizer-scroll", "scene-hub-scroll", "pvp-question-scroll");
        VBox wrap = new VBox(scroll);
        wrap.getStyleClass().add("pvp-panel-body");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        try {
            PvpService.Lobby lobby = PvpService.findById(lobbyId);
            if (lobby == null) {
                error.setText("Lobby data is no longer available.");
                error.setManaged(true);
                error.setVisible(true);
                return wrap;
            }
            subtitle.setText(lobby.quizName() + (hostMode ? "  ·  You hosted this match" : ""));
            List<PvpService.Player> ranked = PvpService.contestants(lobbyId);
            fillPodium(podium, ranked);
            fillStandings(standings, ranked);
            if (ranked.isEmpty()) {
                standings.getChildren().add(muted("No contestants scored in this match."));
            }
        } catch (SQLException ex) {
            error.setText(Database.explain(ex));
            error.setManaged(true);
            error.setVisible(true);
        }
        return wrap;
    }

    private static void fillPodium(HBox podium, List<PvpService.Player> ranked) {
        podium.getChildren().clear();
        if (ranked.isEmpty()) {
            return;
        }
        if (ranked.size() >= 2) {
            podium.getChildren().add(podiumCard(2, ranked.get(1), false));
        } else {
            podium.getChildren().add(spacerPodium());
        }
        if (ranked.size() >= 1) {
            podium.getChildren().add(podiumCard(1, ranked.get(0), true));
        }
        if (ranked.size() >= 3) {
            podium.getChildren().add(podiumCard(3, ranked.get(2), false));
        } else {
            podium.getChildren().add(spacerPodium());
        }
    }

    private static Region spacerPodium() {
        Region gap = new Region();
        gap.setMinWidth(100);
        gap.setPrefWidth(100);
        return gap;
    }

    private static VBox podiumCard(int place, PvpService.Player player, boolean tall) {
        Label placeLabel = new Label(PvpHistory.placementLabel(place));
        placeLabel.getStyleClass().add("pvp-podium-place");
        Label name = new Label(player.username());
        name.getStyleClass().add("pvp-podium-name");
        name.setWrapText(true);
        Label pts = new Label(player.totalPoints() + " pts");
        pts.getStyleClass().add("pvp-podium-score");
        VBox card = new VBox(6, placeLabel, name, pts);
        card.getStyleClass().addAll("pvp-podium-card", tall ? "pvp-podium-card-first" : "pvp-podium-card-other");
        if (place == 1) {
            card.getStyleClass().add("pvp-podium-gold");
        } else if (place == 2) {
            card.getStyleClass().add("pvp-podium-silver");
        } else if (place == 3) {
            card.getStyleClass().add("pvp-podium-bronze");
        }
        card.setAlignment(Pos.CENTER);
        card.setMinWidth(tall ? 120 : 100);
        card.setPrefWidth(tall ? 140 : 110);
        card.setPadding(new Insets(12, 10, 14, 10));
        return card;
    }

    private static void fillStandings(VBox standings, List<PvpService.Player> ranked) {
        standings.getChildren().clear();
        Label heading = new Label("Full standings");
        heading.getStyleClass().add("pvp-section-heading");
        standings.getChildren().add(heading);
        for (int i = 0; i < ranked.size(); i++) {
            PvpService.Player player = ranked.get(i);
            Label row = new Label(PvpHistory.placementLabel(i + 1)
                    + "   " + player.username()
                    + "   —   " + player.totalPoints() + " pts");
            row.getStyleClass().add("pvp-standing-row");
            row.setMaxWidth(Double.MAX_VALUE);
            standings.getChildren().add(row);
        }
    }

    private static Label muted(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("pvp-muted");
        label.setWrapText(true);
        return label;
    }
}