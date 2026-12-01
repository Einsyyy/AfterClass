package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.CharacterAssets;
import com.afterclass.CharacterLook;
import com.afterclass.Outfit;
import com.afterclass.ShopInventory;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.AudioManager;
import com.afterclass.components.CharacterView;
import com.afterclass.components.GameChrome;
import com.afterclass.components.SceneFrame;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public final class CharacterCustomizerPage {

    private static final String[] PARTS = {
            "hair", "eyes", "mouth", "shirt", "pants", "shoes", "hand", "body"
    };
    private static final TabGroup[] TAB_GROUPS = {
            new TabGroup("face", "Face", "hair", "eyes", "mouth"),
            new TabGroup("shirt", "Shirt", "shirt"),
            new TabGroup("pants", "Pants", "pants"),
            new TabGroup("shoes", "Shoes", "shoes"),
            new TabGroup("extra", "Accessories", "hand", "body")
    };
    private static final String[] PAINT_ORDER = {
            "shirt", "pants", "shoes", "hair", "eyes", "mouth", "body", "hand"
    };
    private static final Map<String, Slot> SLOTS = new LinkedHashMap<>();

    /** Part picker and equipped tray — 4 columns in the ~460px card. */
    private static final double PART_TILE_W = 96;
    private static final double PART_TILE_H = 82;
    private static final double PART_TILE_IMG_W = 90;
    private static final double PART_TILE_IMG_H = 74;
    private static final double PART_TILE_GAP = 8;
    private static final double PART_GRID_WRAP = PART_TILE_W * 4 + PART_TILE_GAP * 3;
    /** One stable row for equipped items (keeps the strip short for a larger preview). */
    private static final double WORN_TRAY_SLOT_H = PART_TILE_H + 4;

    static {
        SLOTS.put("hair", new Slot(0.116, -0.146, 0.758, 0.758));
        SLOTS.put("eyes", new Slot(0.348, 0.129, 0.304, 0.304));
        SLOTS.put("mouth", new Slot(0.466, 0.334, 0.074, 0.074));
        SLOTS.put("shirt", new Slot(0.175, 0.245, 0.645, 0.624));
        SLOTS.put("pants", new Slot(0.144, 0.297, 0.712, 0.712));
        SLOTS.put("shoes", new Slot(0.005, 0.004, 1.023, 1.023));
        SLOTS.put("hand", new Slot(0.051, 0.066, 0.895, 0.895));
        SLOTS.put("body", new Slot(0.080, 0.055, 0.872, 0.872));
    }

    private CharacterCustomizerPage() {
    }

    private static Parent cachedRoot;
    private static CustomizerController cachedController;

    public static Parent getOrCreate() {
        return create();
    }

    public static void clearCache() {
        cachedRoot = null;
        cachedController = null;
    }

    public static Parent create() {
        if (cachedRoot != null && cachedController != null) {
            cachedController.onReopen();
            return cachedRoot;
        }

        try {
            CustomizerController controller = new CustomizerController();
            cachedController = controller;
            cachedRoot = controller.build();
            return cachedRoot;
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            cachedRoot = null;
            cachedController = null;
            UiTheme.error("Character", "Could not open Customize Character:\n" + ex.getMessage());
            return HomePage.create();
        }
    }

    private static final class CustomizerController {

        private final Path root = Path.of(System.getProperty("user.dir"), "assets", "character");
        private final Canvas previewCanvas = new Canvas(360, 420);
        private final StackPane previewPane = new StackPane(previewCanvas);
        private final TextField outfitName = new TextField();
        private final ComboBox<Outfit> savedLooks = new ComboBox<>();
        private final FlowPane wornTray = new FlowPane(12, 12);
        private final StackPane wornTrayHost = new StackPane();
        private final ScrollPane wornTrayScroll = new ScrollPane();
        private final Map<String, Path> pending = new LinkedHashMap<>();
        private final Map<String, Path> equipped = new LinkedHashMap<>();
        private final Map<String, PartSection> sections = new LinkedHashMap<>();
        private final Map<Path, Image> images = new LinkedHashMap<>();
        private final Map<Path, Image> thumbs = new LinkedHashMap<>();
        private final Map<String, List<Path>> filesByPart = new LinkedHashMap<>();
        private CharacterView sideCharacter;
        private Image base;
        private final List<TabPage> tabPages = new ArrayList<>();
        private String activeTab = "face";
        CustomizerController() {
            for (String part : PARTS) {
                pending.put(part, null);
                equipped.put(part, null);
            }
        }

        void onReopen() {
            applySavedLook();
            refreshSavedLooks();
        }

        Parent build() {
            HBox tabs = new HBox(3);
            tabs.getStyleClass().add("customizer-tabs");
            tabs.setAlignment(Pos.BOTTOM_LEFT);
            tabs.setPadding(new Insets(0, 0, 0, 8));

            StackPane cardBody = new StackPane();
            VBox.setVgrow(cardBody, Priority.ALWAYS);
            for (TabGroup group : TAB_GROUPS) {
                boolean on = "face".equals(group.id());
                Button tab = customizerTabButton(group.id(), group.title(), on);
                Node body = buildGroupBody(group);
                body.setVisible(on);
                body.setManaged(on);
                tab.setOnAction(e -> showTab(group.id()));
                tabs.getChildren().add(tab);
                cardBody.getChildren().add(body);
                tabPages.add(new TabPage(group.id(), tab, body));
            }

            VBox card = new VBox(cardBody);
            card.getStyleClass().add("customizer-panel");
            card.setPadding(new Insets(16, 10, 14, 14));
            VBox.setVgrow(cardBody, Priority.ALWAYS);
            card.setPrefWidth(460);
            card.setMinWidth(360);
            card.setMaxWidth(520);

            VBox right = new VBox(tabs, card);
            VBox.setVgrow(card, Priority.ALWAYS);

            previewPane.setStyle("-fx-background-color: transparent;");
            previewPane.setMinSize(280, 460);
            previewPane.setPrefSize(320, 540);
            previewPane.setAlignment(Pos.BOTTOM_CENTER);
            previewCanvas.widthProperty().bind(previewPane.widthProperty());
            previewCanvas.heightProperty().bind(previewPane.heightProperty());
            previewPane.widthProperty().addListener((o, a, b) -> redrawPreview());
            previewPane.heightProperty().addListener((o, a, b) -> redrawPreview());
            VBox.setVgrow(previewPane, Priority.ALWAYS);

            StackPane previewHost = new StackPane(previewPane);
            previewHost.setAlignment(Pos.BOTTOM_CENTER);
            previewHost.setStyle("-fx-background-color: transparent;");
            VBox.setVgrow(previewHost, Priority.ALWAYS);

            VBox previewColumn = new VBox(previewHost);
            previewColumn.setFillWidth(true);
            HBox.setHgrow(previewColumn, Priority.ALWAYS);

            VBox savedLooksPanel = buildSavedLooksCard();
            savedLooksPanel.setMaxHeight(Region.USE_PREF_SIZE);

            Region savedPadAbove = new Region();
            Region savedPadBelow = new Region();
            VBox.setVgrow(savedPadAbove, Priority.ALWAYS);
            VBox.setVgrow(savedPadBelow, Priority.ALWAYS);
            VBox savedColumn = new VBox(savedPadAbove, savedLooksPanel, savedPadBelow);
            savedColumn.setMinWidth(savedLooksPanel.getPrefWidth());
            savedColumn.setPrefWidth(savedLooksPanel.getPrefWidth());
            savedColumn.setMaxWidth(savedLooksPanel.getMaxWidth());
            VBox.setVgrow(savedColumn, Priority.NEVER);

            HBox upperLeft = new HBox(14, savedColumn, previewColumn);
            upperLeft.setAlignment(Pos.CENTER_LEFT);
            HBox.setHgrow(upperLeft, Priority.ALWAYS);
            upperLeft.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(upperLeft, Priority.ALWAYS);

            VBox worn = wornPanel();
            worn.setMaxWidth(Double.MAX_VALUE);
            VBox.setVgrow(worn, Priority.NEVER);

            VBox left = new VBox(8, upperLeft, worn);
            left.setFillWidth(true);
            HBox.setHgrow(left, Priority.ALWAYS);
            left.setMaxWidth(Double.MAX_VALUE);

            HBox stage = new HBox(18, left, right);
            stage.setAlignment(Pos.CENTER);
            HBox.setHgrow(left, Priority.ALWAYS);

            BorderPane frame = new BorderPane();
            frame.setTop(SceneFrame.header(null, true, "Customize Character"));
            frame.setCenter(stage);
            frame.setPadding(new Insets(16, 18, 18, 18));
            frame.setPickOnBounds(false);

            StackPane root = new StackPane();
            ImageView background = classroomBackground();
            root.getChildren().addAll(background, frame);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());
            var css = CharacterCustomizerPage.class.getResource("/com/afterclass/customizer.css");
            if (css != null) {
                root.getStylesheets().add(css.toExternalForm());
            }

            sideCharacter = GameChrome.character();
            applySavedLook();
            reload();
            refreshSavedLooks();
            return root;
        }

        private Node buildGroupBody(TabGroup group) {
            boolean wrap = group.parts().length == 1;
            VBox list = new VBox(wrap ? 0 : 12);
            list.setPadding(new Insets(wrap ? 4 : 6, 6, 12, 2));
            list.setAlignment(Pos.TOP_CENTER);
            list.setFillWidth(true);
            list.setStyle("-fx-background-color: transparent;");
            for (String part : group.parts()) {
                PartSection section = new PartSection(part, partLabel(part), wrap, !wrap);
                sections.put(part, section);
                Node row = section.build();
                if (wrap) {
                    VBox.setVgrow(row, Priority.ALWAYS);
                }
                list.getChildren().add(row);
            }
            ScrollPane scroll = new ScrollPane(list);
            scroll.setFitToWidth(true);
            scroll.getStyleClass().add("customizer-scroll");
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
            VBox.setVgrow(scroll, Priority.ALWAYS);
            return scroll;
        }

        private void showTab(String id) {
            if (id.equals(activeTab)) {
                return;
            }
            AudioManager manager = AudioManager.shared();
            if (manager != null) {
                manager.playButtonClick();
            }
            activeTab = id;
            for (TabPage page : tabPages) {
                boolean on = page.id().equals(id);
                updateCustomizerTabSelected(page.tab(), on);
                page.body().setVisible(on);
                page.body().setManaged(on);
            }
            refreshWornTrayStyles();
            for (String part : PARTS) {
                PartSection section = sections.get(part);
                if (section != null) {
                    section.refreshPreviews();
                }
            }
        }

        private boolean isPartOnActiveTab(String part) {
            for (TabGroup group : TAB_GROUPS) {
                if (!group.id().equals(activeTab)) {
                    continue;
                }
                for (String p : group.parts()) {
                    if (p.equals(part)) {
                        return true;
                    }
                }
            }
            return false;
        }

        private void refreshWornTrayStyles() {
            for (Node child : wornTray.getChildren()) {
                if (child instanceof StackPane tile && tile.getUserData() instanceof String wornPart) {
                    tile.setStyle(pieceTileStyle(isPartOnActiveTab(wornPart)));
                }
            }
        }

        private ImageView classroomBackground() {
            return SceneFrame.newClassroomBackgroundView();
        }

        private VBox wornPanel() {
            wornTray.setHgap(PART_TILE_GAP);
            wornTray.setVgap(0);
            wornTray.setPrefWrapLength(3200);
            wornTray.setAlignment(Pos.CENTER_LEFT);

            wornTrayScroll.setContent(wornTray);
            wornTrayScroll.setFitToHeight(true);
            wornTrayScroll.getStyleClass().add("customizer-equipped-scroll");
            wornTrayScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            wornTrayScroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

            Button clear = new Button("Reset");
            clear.getStyleClass().add("customizer-reset");
            clear.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 12));
            clear.setOnAction(e -> clearLook());

            wornTrayHost.getChildren().setAll(wornTrayScroll);
            StackPane.setAlignment(wornTrayScroll, Pos.CENTER_LEFT);
            wornTrayHost.setMinHeight(WORN_TRAY_SLOT_H);
            wornTrayHost.setPrefHeight(WORN_TRAY_SLOT_H);
            wornTrayHost.setMaxHeight(WORN_TRAY_SLOT_H);
            HBox.setHgrow(wornTrayHost, Priority.ALWAYS);

            HBox row = new HBox(10, wornTrayHost, clear);
            row.setAlignment(Pos.CENTER_LEFT);

            VBox card = new VBox(row);
            card.setPadding(new Insets(8, 10, 8, 10));
            card.setMaxWidth(Double.MAX_VALUE);
            card.setMinHeight(WORN_TRAY_SLOT_H + 16);
            card.setPrefHeight(WORN_TRAY_SLOT_H + 16);
            card.setMaxHeight(WORN_TRAY_SLOT_H + 16);
            card.getStyleClass().add("customizer-panel");
            card.getStyleClass().add("customizer-equipped-strip");
            return card;
        }

        private void refreshTray() {
            wornTray.getChildren().clear();
            for (String part : PARTS) {
                if (equipped.get(part) != null) {
                    wornTray.getChildren().add(wornSlot(part));
                }
            }
            refreshWornTrayStyles();
        }

        private StackPane wornSlot(String part) {
            Path file = equipped.get(part);
            StackPane tile = new StackPane();
            tile.setUserData(part);
            tile.setPrefSize(PART_TILE_W, PART_TILE_H);
            if (file != null) {
                ImageView iv = new ImageView(thumbnail(file));
                iv.setFitWidth(PART_TILE_IMG_W);
                iv.setFitHeight(PART_TILE_IMG_H);
                iv.setPreserveRatio(true);
                iv.setSmooth(true);
                tile.getChildren().add(iv);
                tile.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY) {
                        unequipPart(part);
                    }
                });
            }
            tile.setStyle(pieceTileStyle(isPartOnActiveTab(part)));
            javafx.scene.control.Tooltip.install(
                    tile,
                    new javafx.scene.control.Tooltip(partLabel(part) + " — click to remove")
            );
            return tile;
        }

        private void clearLook() {
            for (String part : PARTS) {
                pending.put(part, null);
                equipped.put(part, null);
            }
            rebuildAllSections();
            syncEquippedLook();
            refreshTray();
            redrawPreview();
        }

        private VBox buildSavedLooksCard() {
            Label heading = new Label("SAVED LOOKS");
            heading.getStyleClass().add("customizer-saved-float-heading");
            heading.setMaxWidth(Double.MAX_VALUE);

            savedLooks.setPromptText("Saved Looks");
            savedLooks.getStyleClass().add("customizer-saved-float-combo");
            savedLooks.setMaxWidth(Double.MAX_VALUE);
            savedLooks.getSelectionModel().selectedItemProperty().addListener((obs, prev, selected) -> {
                if (selected != null) {
                    previewSavedLook(selected);
                }
            });

            outfitName.setPromptText("Look name");
            outfitName.setMaxWidth(Double.MAX_VALUE);
            outfitName.getStyleClass().add("customizer-saved-float-field");
            HBox.setHgrow(outfitName, Priority.ALWAYS);

            Button saveLook = UiTheme.compactButton("+");
            saveLook.getStyleClass().add("customizer-saved-add-btn");
            Tooltip.install(saveLook, new Tooltip("Save look"));
            saveLook.setOnAction(e -> {
                User user = User.current();
                if (user == null) {
                    UiTheme.warn("Looks", "Log in before saving a look.");
                    return;
                }
                if (outfitName.getText() == null || outfitName.getText().isBlank()) {
                    UiTheme.warn("Looks", "Enter a look name.");
                    return;
                }
                saveCurrentLook();
            });

            HBox nameRow = new HBox(6, outfitName, saveLook);
            nameRow.setAlignment(Pos.CENTER_LEFT);
            nameRow.setMaxWidth(Double.MAX_VALUE);

            Button equipLook = UiTheme.compactButton("Equip");
            equipLook.setMaxWidth(Double.MAX_VALUE);
            equipLook.setOnAction(e -> equipSelectedLook());
            equipLook.disableProperty().bind(savedLooks.getSelectionModel().selectedItemProperty().isNull());

            Button deleteLook = UiTheme.compactButton("Delete");
            deleteLook.setMaxWidth(Double.MAX_VALUE);
            deleteLook.setOnAction(e -> confirmDeleteSelectedLook());
            deleteLook.disableProperty().bind(savedLooks.getSelectionModel().selectedItemProperty().isNull());

            HBox equipDelete = new HBox(6, equipLook, deleteLook);
            equipDelete.setAlignment(Pos.CENTER);
            HBox.setHgrow(equipLook, Priority.ALWAYS);
            HBox.setHgrow(deleteLook, Priority.ALWAYS);
            equipDelete.setMaxWidth(Double.MAX_VALUE);

            VBox panel = new VBox(6, heading, savedLooks, nameRow, equipDelete);
            panel.getStyleClass().add("customizer-saved-float");
            panel.setAlignment(Pos.TOP_CENTER);
            panel.setFillWidth(true);
            panel.setPrefWidth(245);
            panel.setMinWidth(230);
            panel.setMaxWidth(260);
            panel.setMinHeight(Region.USE_PREF_SIZE);
            panel.setMaxHeight(Region.USE_PREF_SIZE);
            return panel;
        }

        private void confirmDeleteSelectedLook() {
            User user = User.current();
            Outfit outfit = savedLooks.getSelectionModel().getSelectedItem();
            if (user == null || outfit == null) {
                UiTheme.warn("Looks", "Choose a saved look first.");
                return;
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Delete Look");
            confirm.setHeaderText("Delete \"" + outfit.getName() + "\"?");
            confirm.setContentText("This saved outfit will be removed permanently.");
            confirm.showAndWait()
                    .filter(response -> response == ButtonType.OK)
                    .ifPresent(response -> deleteSelectedLook());
        }

        private void applySavedLook() {
            Map<String, String> parts = CharacterLook.parts();
            for (String part : PARTS) {
                selectPartFile(part, parts.getOrDefault(part, ""));
                equipped.put(part, pending.get(part));
            }
            rebuildAllSections();
            refreshTray();
            redrawPreview();
        }

        private void syncEquippedLook() {
            Map<String, String> parts = new LinkedHashMap<>();
            for (String part : PARTS) {
                Path file = equipped.get(part);
                parts.put(part, file == null ? "" : file.getFileName().toString());
            }
            CharacterLook.setAll(parts);
            CharacterLook.saveForCurrentUser();
            if (sideCharacter != null) {
                sideCharacter.reload();
            }
        }

        private void choosePending(String part, Path file) {
            pending.put(part, file);
            sections.get(part).refreshPreviews();
            redrawPreview();
        }

        private void equipPart(String part) {
            equipped.put(part, pending.get(part));
            sections.get(part).refreshPreviews();
            syncEquippedLook();
            refreshTray();
            redrawPreview();
            AudioManager manager = AudioManager.shared();
            if (manager != null) {
                manager.playItemEquip();
            }
        }

        private void unequipPart(String part) {
            pending.put(part, null);
            equipped.put(part, null);
            sections.get(part).refreshPreviews();
            syncEquippedLook();
            refreshTray();
            redrawPreview();
        }

        private void rebuildAllSections() {
            for (String part : PARTS) {
                sections.get(part).rebuild();
            }
        }

        private void previewSavedLook(Outfit outfit) {
            if (outfit == null) {
                return;
            }
            outfitName.setText(outfit.getName());
            for (String part : PARTS) {
                selectPartFile(part, outfit.getParts().getOrDefault(part, ""));
            }
            rebuildAllSections();
            refreshTray();
            redrawPreview();
        }

        private void saveCurrentLook() {
            User user = User.current();
            if (user == null) {
                UiTheme.warn("Looks", "Log in before saving a look.");
                return;
            }
            String label = outfitName.getText() == null ? "" : outfitName.getText().trim();
            if (label.isEmpty()) {
                UiTheme.warn("Looks", "Enter a look name.");
                return;
            }
            Outfit selected = savedLooks.getSelectionModel().getSelectedItem();
            Outfit existing = Outfit.findByName(user.getId(), label);
            if (existing != null && (selected == null || existing.getId() != selected.getId())) {
                UiTheme.warn("Looks", "A look named \"" + label + "\" already exists. Choose a different name.");
                return;
            }
            String message = Outfit.save(user.getId(), label, currentParts(), slotsText());
            if (!message.startsWith("Saved") && !message.startsWith("Updated")) {
                UiTheme.warn("Looks", message);
                return;
            }
            refreshSavedLooks();
            selectSavedLookByName(label);
        }

        private void equipSelectedLook() {
            Outfit outfit = savedLooks.getSelectionModel().getSelectedItem();
            if (outfit == null) {
                UiTheme.warn("Looks", "Choose a saved look first.");
                return;
            }
            for (String part : PARTS) {
                selectPartFile(part, outfit.getParts().getOrDefault(part, ""));
                equipped.put(part, pending.get(part));
            }
            outfitName.setText(outfit.getName());
            rebuildAllSections();
            syncEquippedLook();
            refreshTray();
            redrawPreview();
        }

        private void deleteSelectedLook() {
            User user = User.current();
            Outfit outfit = savedLooks.getSelectionModel().getSelectedItem();
            if (user == null || outfit == null) {
                UiTheme.warn("Looks", "Choose a saved look first.");
                return;
            }
            String deleteMessage = Outfit.delete(user.getId(), outfit.getId());
            if (!deleteMessage.isBlank() && !deleteMessage.startsWith("Look deleted")) {
                UiTheme.warn("Looks", deleteMessage);
                return;
            }
            outfitName.clear();
            savedLooks.getSelectionModel().clearSelection();
            refreshSavedLooks();
        }

        private void refreshSavedLooks() {
            Outfit selected = savedLooks.getSelectionModel().getSelectedItem();
            String keepName = selected == null ? null : selected.getName();
            savedLooks.getItems().clear();
            User user = User.current();
            if (user == null) {
                return;
            }
            savedLooks.getItems().addAll(Outfit.listFor(user.getId()));
            if (keepName != null) {
                selectSavedLookByName(keepName);
            }
        }

        private void selectSavedLookByName(String name) {
            for (Outfit outfit : savedLooks.getItems()) {
                if (outfit.getName().equalsIgnoreCase(name)) {
                    savedLooks.getSelectionModel().select(outfit);
                    return;
                }
            }
        }

        private Map<String, String> currentParts() {
            Map<String, String> parts = new LinkedHashMap<>();
            for (String part : PARTS) {
                Path file = pending.get(part) != null ? pending.get(part) : equipped.get(part);
                parts.put(part, file == null ? "" : file.getFileName().toString());
            }
            return parts;
        }

        private String slotsText() {
            StringBuilder text = new StringBuilder();
            for (String part : PARTS) {
                Slot slot = SLOTS.get(part);
                text.append(part).append(' ')
                        .append(format(slot.x())).append(' ')
                        .append(format(slot.y())).append(' ')
                        .append(format(slot.w())).append(' ')
                        .append(format(slot.h())).append(System.lineSeparator());
            }
            return text.toString();
        }

        private void selectPartFile(String part, String fileName) {
            if (fileName == null || fileName.isBlank()) {
                pending.put(part, null);
                return;
            }
            User user = User.current();
            if (user != null) {
                Path resolved = CharacterAssets.resolveEquippableFile(
                        part, fileName, ShopInventory.ownedKeys(user.getId()));
                if (resolved != null && Files.exists(resolved)) {
                    pending.put(part, resolved);
                    return;
                }
            }
            for (Path file : partFiles(part)) {
                if (file.getFileName().toString().equals(fileName)) {
                    pending.put(part, file);
                    return;
                }
            }
            pending.put(part, null);
        }

        private void reload() {
            images.clear();
            thumbs.clear();
            filesByPart.clear();
            User user = User.current();
            for (String part : PARTS) {
                if (user == null) {
                    filesByPart.put(part, CharacterAssets.listFree(part).stream()
                            .map(CharacterAssets.AssetItem::path)
                            .toList());
                } else {
                    filesByPart.put(part, CharacterAssets.listEquippableFiles(part, user.getId()));
                }
            }
            base = readImage(baseFile());
            for (String part : PARTS) {
                Path current = equipped.get(part);
                if (current != null && !Files.exists(current)) {
                    equipped.put(part, null);
                }
                Path choice = pending.get(part);
                if (choice != null && !Files.exists(choice)) {
                    pending.put(part, null);
                }
            }
            if (base == null) {
                UiTheme.error("Character", "Missing base image in " + root);
            }
            rebuildAllSections();
            refreshTray();
            redrawPreview();
            if (sideCharacter != null) {
                sideCharacter.reload();
            }
        }

        private void saveSlots() {
            try {
                Files.writeString(root.resolve("slots.txt"), slotsText());
            } catch (IOException ex) {
                UiTheme.error("Character", "Could not save the coordinates.");
            }
        }

        private Path baseFile() {
            for (String name : List.of("base.png", "base.jpg", "base.jpeg")) {
                Path path = root.resolve(name);
                if (Files.exists(path)) {
                    return path;
                }
            }
            return null;
        }

        private List<Path> partFiles(String part) {
            List<Path> cached = filesByPart.get(part);
            if (cached != null) {
                return cached;
            }
            User user = User.current();
            List<Path> files = user == null
                    ? CharacterAssets.listFree(part).stream().map(CharacterAssets.AssetItem::path).toList()
                    : CharacterAssets.listEquippableFiles(part, user.getId());
            filesByPart.put(part, files);
            return files;
        }

        private Image imageFor(String part) {
            return readImage(pending.get(part));
        }

        private Image readImage(Path path) {
            if (path == null) {
                return null;
            }
            if (images.containsKey(path)) {
                return images.get(path);
            }
            Image image = new Image(path.toUri().toString(), 480, 640, true, true, true);
            images.put(path, image);
            image.progressProperty().addListener((obs, old, progress) -> {
                if (progress.doubleValue() >= 1.0) {
                    javafx.application.Platform.runLater(this::redrawPreview);
                }
            });
            return image;
        }

        private Image thumbnail(Path file) {
            if (thumbs.containsKey(file)) {
                return thumbs.get(file);
            }
            Image source = new Image(file.toUri().toString(), 256, 256, true, true, false);
            Image icon = cropToContent(source);
            thumbs.put(file, icon);
            return icon;
        }

        /** Drops empty padding so a small outfit or accessory fills its tile. */
        private static Image cropToContent(Image source) {
            PixelReader reader = source.getPixelReader();
            int w = (int) source.getWidth();
            int h = (int) source.getHeight();
            if (reader == null || w <= 0 || h <= 0) {
                return source;
            }
            int minX = w;
            int minY = h;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (reader.getColor(x, y).getOpacity() > 0.08) {
                        if (x < minX) {
                            minX = x;
                        }
                        if (y < minY) {
                            minY = y;
                        }
                        if (x > maxX) {
                            maxX = x;
                        }
                        if (y > maxY) {
                            maxY = y;
                        }
                    }
                }
            }
            if (maxX < minX || maxY < minY) {
                return source;
            }
            int pad = 1;
            minX = Math.max(0, minX - pad);
            minY = Math.max(0, minY - pad);
            maxX = Math.min(w - 1, maxX + pad);
            maxY = Math.min(h - 1, maxY + pad);
            return new WritableImage(reader, minX, minY, maxX - minX + 1, maxY - minY + 1);
        }

        private static String pieceTileStyle(boolean selected) {
            String effect = selected
                    ? "-fx-effect: dropshadow(gaussian, rgba(117, 28, 43, 0.35), 8, 0.22, 0, 0);"
                    : "";
            return "-fx-background-color: " + (selected ? "#F7F0E6" : "white") + ";"
                    + "-fx-background-radius: 14;"
                    + "-fx-cursor: hand;"
                    + "-fx-border-color: #751C2B;"
                    + "-fx-border-width: " + (selected ? 3 : 2) + ";"
                    + "-fx-border-radius: 14;"
                    + effect;
        }

        private void redrawPreview() {
            GraphicsContext g = previewCanvas.getGraphicsContext2D();
            double w = previewCanvas.getWidth();
            double h = previewCanvas.getHeight();
            g.clearRect(0, 0, w, h);
            if (base == null || base.getProgress() < 1 || base.getWidth() <= 0) {
                return;
            }
            double availableWidth = w - 24;
            double availableHeight = h - 24;
            double scale = Math.min(availableWidth / base.getWidth(), availableHeight / base.getHeight());
            double width = Math.max(1, base.getWidth() * scale);
            double height = Math.max(1, base.getHeight() * scale);
            double x = (w - width) / 2;
            double y = (h - height) / 2;
            g.drawImage(base, x, y, width, height);
            for (String part : PAINT_ORDER) {
                Image layer = imageFor(part);
                if (layer != null) {
                    drawPart(g, layer, x, y, width, height, SLOTS.get(part));
                }
            }
        }

        private void drawPart(
                GraphicsContext g,
                Image layer,
                double x,
                double y,
                double width,
                double height,
                Slot slot
        ) {
            if (slot == null) {
                g.drawImage(layer, x, y, width, height);
                return;
            }
            double slotX = x + slot.x() * width;
            double slotY = y + slot.y() * height;
            double slotW = Math.max(1, slot.w() * width);
            double slotH = Math.max(1, slot.h() * height);
            double fit = Math.min(slotW / layer.getWidth(), slotH / layer.getHeight());
            double drawW = Math.max(1, layer.getWidth() * fit);
            double drawH = Math.max(1, layer.getHeight() * fit);
            double drawX = slotX + (slotW - drawW) / 2;
            double drawY = slotY + (slotH - drawH) / 2;
            g.drawImage(layer, drawX, drawY, drawW, drawH);
        }

        private static boolean same(Path a, Path b) {
            if (a == null && b == null) {
                return true;
            }
            if (a == null || b == null) {
                return false;
            }
            return a.equals(b);
        }

        private final class PartSection {
            private final String part;
            private final String title;
            private final boolean singlePartTab;
            private final boolean showTitle;
            private final FlowPane previews;
            private VBox root;

            PartSection(String part, String title, boolean singlePartTab, boolean showTitle) {
                this.part = part;
                this.title = title;
                this.singlePartTab = singlePartTab;
                this.showTitle = showTitle;
                previews = new FlowPane(PART_TILE_GAP, PART_TILE_GAP);
                previews.setPrefWrapLength(PART_GRID_WRAP);
                previews.setAlignment(Pos.TOP_CENTER);
                previews.setStyle("-fx-background-color: transparent;");
            }

            VBox build() {
                if (showTitle) {
                    Label sectionTitle = customizerSectionLabel(title);
                    HBox titleRow = new HBox(sectionTitle);
                    titleRow.setAlignment(Pos.CENTER);
                    titleRow.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(sectionTitle, Priority.ALWAYS);
                    root = new VBox(10, titleRow, previews);
                } else {
                    root = new VBox(previews);
                }
                root.getStyleClass().add("customizer-part-section");
                root.setAlignment(Pos.TOP_CENTER);
                root.setMaxWidth(Double.MAX_VALUE);
                if (singlePartTab) {
                    VBox.setVgrow(previews, Priority.ALWAYS);
                    VBox.setVgrow(root, Priority.ALWAYS);
                }
                return root;
            }

            void rebuild() {
                previews.getChildren().clear();
                previews.getChildren().add(previewTile(null, "None"));
                for (Path file : partFiles(part)) {
                    previews.getChildren().add(previewTile(file, file.getFileName().toString()));
                }
                refreshPreviews();
            }

            void refreshPreviews() {
                for (var child : previews.getChildren()) {
                    if (child instanceof StackPane tile && tile.getUserData() instanceof PathOrNone data) {
                        stylePreviewTile(tile, data.path());
                    }
                }
            }

            private StackPane previewTile(Path file, String tip) {
                StackPane tile = new StackPane();
                tile.setUserData(new PathOrNone(file));
                if (file == null) {
                    Label none = new Label("None");
                    none.setStyle("-fx-text-fill: #751C2B; -fx-font-size: 12px; -fx-font-weight: bold;");
                    tile.getChildren().add(none);
                } else {
                    ImageView iv = new ImageView(thumbnail(file));
                    iv.setFitWidth(PART_TILE_IMG_W);
                    iv.setFitHeight(PART_TILE_IMG_H);
                    iv.setPreserveRatio(true);
                    iv.setSmooth(true);
                    tile.getChildren().add(iv);
                }
                tile.setPrefSize(PART_TILE_W, PART_TILE_H);
                tile.setStyle(pieceTileStyle(false));
                javafx.scene.control.Tooltip.install(tile, new javafx.scene.control.Tooltip(tip));
                tile.setOnMouseClicked(e -> {
                    if (e.getButton() == MouseButton.PRIMARY) {
                        choosePending(part, file);
                        equipPart(part);
                    }
                });
                stylePreviewTile(tile, file);
                return tile;
            }

            private void stylePreviewTile(StackPane tile, Path file) {
                Path worn = equipped.get(part);
                tile.setStyle(pieceTileStyle(same(worn, file)));
            }
        }

        private record PathOrNone(Path path) {
        }
    }

    private static String capitalize(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private static String partLabel(String part) {
        if (part.equals("hand") || part.equals("body")) {
            return "Accessory (" + capitalize(part) + ")";
        }
        return capitalize(part);
    }

    private static Label customizerSectionLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("customizer-section-label");
        label.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 16));
        label.setMaxWidth(Double.MAX_VALUE);
        label.setAlignment(Pos.CENTER);
        return label;
    }

    private static String format(double value) {
        return String.format(Locale.US, "%.3f", value);
    }

    private static Button customizerTabButton(String id, String label, boolean selected) {
        Button button = new Button();
        button.setGraphic(customizerTabIcon(id));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().addAll("scene-hub-tab", "scene-hub-tab-compact", "customizer-tab-icon");
        updateCustomizerTabSelected(button, selected);
        Tooltip.install(button, new Tooltip(label));
        return button;
    }

    private static void updateCustomizerTabSelected(Button tab, boolean selected) {
        tab.setEffect(null);
        tab.setStyle(null);
        if (selected) {
            if (!tab.getStyleClass().contains("scene-hub-tab-selected")) {
                tab.getStyleClass().add("scene-hub-tab-selected");
            }
            if (!tab.getStyleClass().contains("customizer-tab-active")) {
                tab.getStyleClass().add("customizer-tab-active");
            }
        } else {
            tab.getStyleClass().remove("scene-hub-tab-selected");
            tab.getStyleClass().remove("customizer-tab-active");
        }
    }

    private static final Map<String, String> TAB_ICON_FILES = Map.of(
            "face", "face logo.png",
            "shirt", "shirtlogo.png",
            "pants", "pantslogo.png",
            "shoes", "shoeslogo.png",
            "extra", "accessorylogo.png");

    private static final Map<String, Double> TAB_ICON_FIT = Map.of(
            "face", 30.0,
            "shirt", 30.0,
            "pants", 30.0,
            "shoes", 30.0,
            "extra", 28.0);

    private static final Map<String, Image> TAB_ICON_IMAGES = new HashMap<>();

    private static Image loadCustomizerTabIcon(String filename) {
        return TAB_ICON_IMAGES.computeIfAbsent(filename, name -> {
            var url = CharacterCustomizerPage.class.getResource("/com/afterclass/images/" + name);
            if (url == null) {
                throw new IllegalStateException("Customize tab icon not found: " + name);
            }
            return new Image(url.toExternalForm(), 0, 0, true, true, true);
        });
    }

    private static Node customizerTabIcon(String id) {
        String file = TAB_ICON_FILES.get(id);
        double fit = TAB_ICON_FIT.getOrDefault(id, 30.0);
        ImageView view = new ImageView();
        view.setPreserveRatio(true);
        view.setSmooth(true);
        if (file != null) {
            view.setImage(loadCustomizerTabIcon(file));
        }
        view.setFitWidth(fit);
        view.setFitHeight(fit);
        StackPane box = new StackPane(view);
        box.getStyleClass().add("customizer-tab-icon-graphic");
        box.setMinSize(48, 44);
        box.setMaxSize(48, 44);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private record TabGroup(String id, String title, String... parts) {
    }

    private record TabPage(String id, Button tab, Node body) {
    }

    private record Slot(double x, double y, double w, double h) {
    }
}