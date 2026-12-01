package com.afterclass.components;

import com.afterclass.App;
import com.afterclass.PlayerSession;
import com.afterclass.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/** Single post-login shell: plum sidebar, cream top bar, one character. */
public final class GameChrome {

    private static BorderPane shell;
    private static VBox centerColumn;
    private static Node current;
    private static CharacterView character;
    private static Label titleLabel;
    private static Label nameLabel;
    private static Label coinsLabel;
    private static final java.util.Map<String, Button> NAV = new java.util.LinkedHashMap<>();

    private GameChrome() {
    }

    public static BorderPane withCharacter(Node content) {
        ensure();
        if (current != null && current != content) {
            centerColumn.getChildren().remove(current);
        }
        if (content.getParent() == null) {
            centerColumn.getChildren().add(content);
            VBox.setVgrow(content, Priority.ALWAYS);
        }
        current = content;
        return shell;
    }

    public static void refreshHeader(String title) {
        if (titleLabel == null) {
            return;
        }
        titleLabel.setText(title == null ? "" : title);
        User user = User.current();
        nameLabel.setText(user == null ? "" : user.getUsername());
        coinsLabel.setText(PlayerSession.points() + " coins");
        mark(sectionFor(title));
    }

    public static void discard() {
        shell = null;
        centerColumn = null;
        current = null;
        character = null;
        titleLabel = null;
        nameLabel = null;
        coinsLabel = null;
        NAV.clear();
    }

    public static CharacterView character() {
        return character;
    }

    public static CharacterView characterOf(BorderPane chrome) {
        if (character != null && chrome == shell) {
            return character;
        }
        if (chrome != null && chrome.getLeft() instanceof CharacterView view) {
            return view;
        }
        return character;
    }

    private static void ensure() {
        if (shell != null) {
            return;
        }
        character = new CharacterView();
        character.useSceneBackground();
        character.setMinWidth(120);
        character.setPrefWidth(160);
        character.setMaxWidth(176);
        character.setPrefHeight(200);
        character.setMaxHeight(220);

        Label brand = new Label("AfterClass");
        brand.getStyleClass().add("sidebar-brand");

        VBox nav = new VBox(4,
                item("home", "Dashboard", App::showDashboard),
                item("academic", "Academic", App::showCampaign),
                item("solo", "Solo", App::showSolo),
                item("pvp", "PvP", App::showPvp),
                item("shop", "Shop", App::showShop),
                item("customize", "Customize", App::showCustomizer),
                item("history", "History", App::showHistory),
                item("about", "About", App::showAbout)
        );

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        VBox sidebar = new VBox(8, brand, nav, spacer, character);
        sidebar.setPadding(new Insets(16, 12, 12, 12));
        sidebar.setPrefWidth(196);
        sidebar.setMinWidth(180);
        sidebar.setMaxWidth(200);
        sidebar.getStyleClass().add("sidebar");

        titleLabel = new Label("AfterClass");
        titleLabel.getStyleClass().add("topbar-title");
        nameLabel = new Label();
        nameLabel.getStyleClass().add("topbar-meta");
        coinsLabel = new Label();
        coinsLabel.getStyleClass().add("topbar-meta");
        Button logout = new Button("Logout");
        logout.getStyleClass().add("btn-quiet");
        logout.setOnAction(e -> App.promptSignOutOrExit());
        Region gap = new Region();
        HBox.setHgrow(gap, Priority.ALWAYS);
        HBox topBar = new HBox(16, titleLabel, gap, nameLabel, coinsLabel, logout);
        topBar.setAlignment(Pos.CENTER_LEFT);
        topBar.setPadding(new Insets(10, 16, 10, 16));
        topBar.getStyleClass().add("topbar");

        centerColumn = new VBox(topBar);
        centerColumn.getStyleClass().add("shell");
        VBox.setVgrow(centerColumn, Priority.ALWAYS);

        shell = new BorderPane();
        shell.setLeft(sidebar);
        shell.setCenter(centerColumn);
        shell.getStyleClass().add("shell");
        refreshHeader("AfterClass");
    }

    private static Button item(String id, String text, Runnable action) {
        Button button = new Button(text);
        button.getStyleClass().add("nav-item");
        button.setMaxWidth(Double.MAX_VALUE);
        if (action == null) {
            button.setDisable(true);
        } else {
            button.setOnAction(e -> action.run());
        }
        NAV.put(id, button);
        return button;
    }

    private static void mark(String id) {
        for (var entry : NAV.entrySet()) {
            Button button = entry.getValue();
            button.getStyleClass().remove("nav-item-active");
            if (entry.getKey().equals(id)) {
                button.getStyleClass().add("nav-item-active");
            }
        }
    }

    private static String sectionFor(String title) {
        if (title == null) {
            return "";
        }
        String text = title.toLowerCase();
        if (text.contains("academic") || text.contains("lesson") || text.contains("exam")
                || text.startsWith("campaign")) {
            return "academic";
        }
        if (text.contains("solo") || text.contains("quiz")) {
            return "solo";
        }
        if (text.contains("pvp") || text.contains("lobby")) {
            return "pvp";
        }
        if (text.contains("shop")) {
            return "shop";
        }
        if (text.contains("custom")) {
            return "customize";
        }
        if (text.contains("history")) {
            return "history";
        }
        if (text.contains("home") || text.contains("dashboard")) {
            return "home";
        }
        return "";
    }
}
