package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.PvpService;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.sql.SQLException;

public final class PvpJoinPage {

    private PvpJoinPage() {
    }

    public static Parent create() {
        Label title = UiTheme.title("Join Lobby");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);

        Label hero = new Label("Enter the room code from your host");
        hero.getStyleClass().add("pvp-section-heading");
        hero.setAlignment(Pos.CENTER);
        hero.setMaxWidth(Double.MAX_VALUE);

        TextField codeField = new TextField();
        codeField.setPromptText("------");
        codeField.getStyleClass().addAll("pvp-field", "pvp-code-field");
        codeField.setMaxWidth(320);
        codeField.setPrefWidth(300);
        codeField.setFont(Font.font("Consolas", FontWeight.BOLD, 26));
        codeField.textProperty().addListener((obs, oldText, text) -> {
            if (text == null) {
                return;
            }
            String upper = text.toUpperCase().replaceAll("[^A-Z0-9]", "");
            if (upper.length() > 6) {
                upper = upper.substring(0, 6);
            }
            if (!upper.equals(text)) {
                codeField.setText(upper);
            }
            codeField.getStyleClass().remove("pvp-code-field-valid");
            codeField.getStyleClass().remove("pvp-code-field-invalid");
            if (upper.length() == 6) {
                codeField.getStyleClass().add("pvp-code-field-valid");
            } else if (!upper.isEmpty()) {
                codeField.getStyleClass().add("pvp-code-field-invalid");
            }
        });

        Label status = new Label(" ");
        status.getStyleClass().add("pvp-status");
        status.setWrapText(true);
        status.setMaxWidth(400);
        status.setMinHeight(44);
        status.setAlignment(Pos.CENTER);

        Button join = UiTheme.primaryButton("Join");
        join.setPrefWidth(160);
        join.setOnAction(e -> joinLobby(codeField, status));

        Button back = UiTheme.secondaryButton("Back");
        back.setPrefWidth(160);
        back.setOnAction(e -> App.showPvp());

        HBox actions = new HBox(12, join, back);
        actions.setAlignment(Pos.CENTER);
        actions.setPadding(new Insets(8, 0, 4, 0));

        VBox codeCard = new VBox(10, hero, codeField);
        codeCard.getStyleClass().addAll("pvp-panel-card", "pvp-join-code-card");
        codeCard.setAlignment(Pos.CENTER);
        codeCard.setMaxWidth(400);

        VBox content = new VBox(14, title, codeCard, status, actions);
        content.getStyleClass().addAll("pvp-panel-body", "pvp-join-panel");
        content.setAlignment(Pos.TOP_CENTER);
        content.setFillWidth(true);

        return SceneFrame.pvpDashboardHubCompact("PvP", content);
    }

    private static void joinLobby(TextField codeField, Label status) {
        User user = User.current();
        if (user == null) {
            status.setText("Log in first.");
            return;
        }
        String result = PvpService.joinLobby(codeField.getText(), user.getId(), user.getUsername());
        if (!result.startsWith("OK:")) {
            status.setText(result);
            status.getStyleClass().remove("pvp-status-success");
            if (!status.getStyleClass().contains("pvp-status-error")) {
                status.getStyleClass().add("pvp-status-error");
            }
            return;
        }
        status.getStyleClass().remove("pvp-status-error");
        if (!status.getStyleClass().contains("pvp-status-success")) {
            status.getStyleClass().add("pvp-status-success");
        }
        status.setText("Joining lobby…");
        int lobbyId = Integer.parseInt(result.substring(3));
        try {
            PvpService.Lobby lobby = PvpService.findById(lobbyId);
            if (lobby == null) {
                status.setText("Joined but lobby could not be opened.");
                return;
            }
            App.showPvpLobby(lobby.code());
        } catch (SQLException ex) {
            status.setText(com.afterclass.Database.explain(ex));
        }
    }
}