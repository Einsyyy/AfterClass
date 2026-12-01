package com.afterclass.components;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

/** Horizontal burgundy banner: bust portrait left, username right (PvP reference layout). */
public final class PvpPlayerBanner extends HBox {

    private final CharacterView portrait;
    private final Label name;
    private final Label roleBadge;
    private int userId;

    public PvpPlayerBanner(int userId, String username) {
        this.userId = userId;
        getStyleClass().add("pvp-player-banner");
        setAlignment(Pos.CENTER_LEFT);
        setFillHeight(true);

        portrait = new CharacterView();
        portrait.useBannerPortrait();
        portrait.setEquippedUser(userId);
        StackPane portraitSlot = new StackPane(portrait);
        portraitSlot.getStyleClass().add("pvp-player-banner-portrait");
        portraitSlot.setAlignment(Pos.CENTER);
        portraitSlot.setPickOnBounds(false);

        name = new Label(username == null ? "" : username);
        name.getStyleClass().add("pvp-player-banner-name");
        name.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 14));
        name.setWrapText(false);
        name.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(name, Priority.ALWAYS);

        roleBadge = new Label();
        roleBadge.getStyleClass().add("pvp-player-banner-badge");
        roleBadge.setManaged(false);
        roleBadge.setVisible(false);

        VBox nameCol = new VBox(2, roleBadge, name);
        nameCol.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(nameCol, Priority.ALWAYS);

        getChildren().addAll(portraitSlot, nameCol);
    }

    public void update(int userId, String username) {
        this.userId = userId;
        name.setText(username == null ? "" : username);
        portrait.setEquippedUser(userId);
    }

    public void setHostBadge(boolean host) {
        roleBadge.setText(host ? "HOST" : "");
        roleBadge.setManaged(host);
        roleBadge.setVisible(host);
        if (host) {
            getStyleClass().add("pvp-player-banner-host");
        } else {
            getStyleClass().remove("pvp-player-banner-host");
        }
    }

    public String username() {
        return name.getText();
    }

    public int userId() {
        return userId;
    }
}