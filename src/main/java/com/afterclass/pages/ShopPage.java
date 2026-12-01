package com.afterclass.pages;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.afterclass.App;
import com.afterclass.CharacterAssets;
import com.afterclass.CharacterLook;
import com.afterclass.PlayerSession;
import com.afterclass.ShopInventory;
import com.afterclass.UiTheme;
import com.afterclass.User;
import com.afterclass.components.AudioManager;
import com.afterclass.components.CharacterView;
import com.afterclass.components.GameChrome;
import com.afterclass.components.SceneFrame;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ContentDisplay;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

public final class ShopPage {

    private static final int THUMB = 64;

    /** Match Customizer tile size; Shop uses four columns per row. */
    private static final double PART_TILE_W = 96;
    private static final double PART_TILE_H = 82;
    private static final double PART_TILE_IMG_W = 90;
    private static final double PART_TILE_IMG_H = 74;
    private static final double PART_TILE_GAP = 8;
    private static final int SHOP_GRID_COLUMNS = 4;
    private static final double SHOP_GRID_WRAP =
            PART_TILE_W * SHOP_GRID_COLUMNS + PART_TILE_GAP * (SHOP_GRID_COLUMNS - 1);

    private static final String[] CATEGORIES = {
            "hair", "eyes", "mouth", "shirt", "pants", "shoes", "hand", "body"
    };

    private static final ShopTabGroup[] SHOP_TAB_GROUPS = {
            new ShopTabGroup("face", "Face", "hair", "eyes", "mouth"),
            new ShopTabGroup("shirt", "Shirt", "shirt"),
            new ShopTabGroup("pants", "Pants", "pants"),
            new ShopTabGroup("shoes", "Shoes", "shoes"),
            new ShopTabGroup("extra", "Accessories", "hand", "body"),
    };

    private static final String[] PAINT_ORDER = {
            "shirt", "pants", "shoes", "hair", "eyes", "mouth", "body", "hand"
    };

    private static final Map<String, Slot> SLOTS = new LinkedHashMap<>();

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

    private ShopPage() {
    }

    private static Parent cachedRoot;
    private static ShopController cachedController;

    public static Parent getOrCreate() {
        return create();
    }

    public static void clearCache() {
        cachedRoot = null;
        cachedController = null;
    }

    public static Parent create() {
        if (User.current() == null) {
            UiTheme.warn("Shop", "Log in first.");
            return HomePage.create();
        }

        if (cachedRoot != null && cachedController != null) {
            cachedController.refreshCoins();
            return cachedRoot;
        }

        try {
            ShopController controller = new ShopController();
            cachedController = controller;
            cachedRoot = controller.build();
            return cachedRoot;
        } catch (RuntimeException ex) {
            ex.printStackTrace();
            cachedRoot = null;
            cachedController = null;
            UiTheme.error("Shop", "Could not open the shop:\n" + ex.getMessage());
            return HomePage.create();
        }
    }

    private static final class ShopController {

        private final Label pointsLabel = new Label();

        private final Map<String, Path> previewOverrides = new LinkedHashMap<>();

        private final Map<Path, Image> imageCache = new LinkedHashMap<>();
        private final Map<Path, Image> thumbCache = new LinkedHashMap<>();

        private final Map<String, FlowPane> categoryRows = new LinkedHashMap<>();

        private final Canvas previewCanvas = new Canvas(360, 420);
        private final StackPane previewPane = new StackPane(previewCanvas);

        private CharacterView sideCharacter;

        private CharacterAssets.AssetItem selectedIndividual;

        private StackPane selectedIndividualTile;

        private final Set<String> loadedCategories = new HashSet<>();

        private final List<ShopTabPage> tabPages = new ArrayList<>();
        private String activeTab = "face";

        private HBox actionBar;
        private Button buyButton;

        Parent build() {
            buyButton = shopActionButton(
                    "Buy now (" + CharacterAssets.INDIVIDUAL_PRICE + " pts)",
                    true
            );
            buyButton.setOnAction(e -> buySelectedIndividual());
            actionBar = new HBox(buyButton);
            actionBar.setAlignment(Pos.CENTER_LEFT);
            actionBar.setPadding(new Insets(4, 4, 0, 4));

            HBox tabs = new HBox(3);
            tabs.getStyleClass().add("customizer-tabs");
            tabs.setAlignment(Pos.BOTTOM_LEFT);
            tabs.setPadding(new Insets(0, 0, 0, 8));

            StackPane cardBody = new StackPane();
            VBox.setVgrow(cardBody, Priority.ALWAYS);
            for (ShopTabGroup group : SHOP_TAB_GROUPS) {
                boolean on = "face".equals(group.id());
                Button tab = shopTabButton(group.id(), group.title(), on);
                Node body = buildShopTabBody(group);
                body.setVisible(on);
                body.setManaged(on);
                tab.setOnAction(e -> showShopTab(group.id()));
                tabs.getChildren().add(tab);
                cardBody.getChildren().add(body);
                tabPages.add(new ShopTabPage(group.id(), tab, body));
            }

            VBox card = new VBox(8, cardBody, actionBar);
            card.getStyleClass().addAll("customizer-panel", "scene-hub-panel-has-floating-title");
            VBox.setVgrow(cardBody, Priority.ALWAYS);
            card.setPrefWidth(460);
            card.setMinWidth(360);
            card.setMaxWidth(520);

            javafx.scene.layout.StackPane panelShell = SceneFrame.floatingTitlePanel(card, "Shop");

            VBox right = new VBox(tabs, panelShell);
            VBox.setVgrow(panelShell, Priority.ALWAYS);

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
            previewColumn.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(previewColumn, Priority.ALWAYS);
            VBox.setVgrow(previewColumn, Priority.ALWAYS);

            VBox left = new VBox(previewColumn);
            left.setFillWidth(true);
            left.setAlignment(Pos.BOTTOM_CENTER);
            HBox.setHgrow(left, Priority.ALWAYS);
            left.setMaxWidth(Double.MAX_VALUE);

            HBox stage = new HBox(18, left, right);
            stage.setAlignment(Pos.CENTER);
            HBox.setHgrow(left, Priority.ALWAYS);

            BorderPane frame = new BorderPane();
            frame.setTop(SceneFrame.header(pointsLabel, true, "Shop"));
            frame.setCenter(stage);
            frame.setPadding(new Insets(16, 18, 18, 18));
            frame.setPickOnBounds(false);

            StackPane root = new StackPane();
            ImageView background = classroomBackground();
            root.getChildren().addAll(background, frame);
            background.fitWidthProperty().bind(root.widthProperty());
            background.fitHeightProperty().bind(root.heightProperty());

            var customizerCss = ShopPage.class.getResource("/com/afterclass/customizer.css");
            if (customizerCss != null) {
                root.getStylesheets().add(customizerCss.toExternalForm());
            }
            var shopCss = ShopPage.class.getResource("/com/afterclass/shop.css");
            if (shopCss != null) {
                root.getStylesheets().add(shopCss.toExternalForm());
            }

            sideCharacter = GameChrome.character();
            refreshAll();
            showShopTab("face");
            redrawPreview();
            return root;
        }

        private void showShopTab(String id) {
            activeTab = id;
            for (ShopTabPage page : tabPages) {
                boolean on = page.id().equals(id);
                updateShopTabSelected(page.tab(), on);
                page.body().setVisible(on);
                page.body().setManaged(on);
            }
        }

        private Node buildShopTabBody(ShopTabGroup group) {
            boolean wrap = group.parts().length == 1;
            VBox list = new VBox(wrap ? 0 : 12);
            list.setPadding(new Insets(wrap ? 4 : 6, 6, 12, 2));
            list.setAlignment(Pos.TOP_CENTER);
            list.setFillWidth(true);
            list.setStyle("-fx-background-color: transparent;");
            for (String part : group.parts()) {
                list.getChildren().add(categorySection(part, !wrap));
            }
            return shopScroll(list);
        }

        private VBox categorySection(String category, boolean showTitle) {
            FlowPane grid = new FlowPane(PART_TILE_GAP, PART_TILE_GAP);
            grid.setPrefWrapLength(SHOP_GRID_WRAP);
            grid.setAlignment(Pos.TOP_CENTER);
            grid.setMaxWidth(Double.MAX_VALUE);
            categoryRows.put(category, grid);

            VBox section;
            if (showTitle) {
                HBox titleRow = new HBox(shopCategoryLabel(partLabel(category)));
                titleRow.setAlignment(Pos.CENTER);
                titleRow.setMaxWidth(Double.MAX_VALUE);
                section = new VBox(8, titleRow, grid);
            } else {
                section = new VBox(grid);
            }
            section.getStyleClass().add("customizer-part-section");
            section.setAlignment(Pos.TOP_CENTER);
            section.setMaxWidth(Double.MAX_VALUE);
            return section;
        }

        private static Label shopCategoryLabel(String text) {
            Label label = new Label(text);
            label.getStyleClass().add("customizer-section-label");
            label.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 13));
            return label;
        }

        private ScrollPane shopScroll(VBox content) {
            ScrollPane scroll = new ScrollPane(content);
            scroll.setFitToWidth(true);
            scroll.getStyleClass().addAll("customizer-scroll", "shop-scroll", "scene-hub-scroll");
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
            VBox.setVgrow(scroll, Priority.ALWAYS);
            return scroll;
        }

        private Button shopActionButton(String text, boolean primary) {
            Button button = primary ? UiTheme.primaryButton(text) : UiTheme.secondaryButton(text);
            button.setFont(Font.font("Arial", FontWeight.BOLD, 13));
            button.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(button, Priority.ALWAYS);
            return button;
        }

        // =========================================================
        // CLASSROOM BACKGROUND
        // =========================================================

        private ImageView classroomBackground() {
            ImageView background = SceneFrame.newClassroomBackgroundView();

            background.setPreserveRatio(false);
            background.setMouseTransparent(true);

            return background;
        }

        // =========================================================
        // REFRESH SHOP
        // =========================================================

        void refreshCoins() {
            pointsLabel.setText(PlayerSession.points() + " Coins");
        }

        private void refreshAll() {
            loadedCategories.clear();
            for (FlowPane row : categoryRows.values()) {
                row.getChildren().clear();
            }
            refreshPoints();
            loadAllCategories();
            clearPreview();
        }

        private void refreshPoints() {
            pointsLabel.setText(PlayerSession.points() + " Coins");
        }

        private void loadAllCategories() {
            for (String category : CATEGORIES) {
                loadCategory(category);
            }
        }

        // =========================================================
        // LOAD INDIVIDUAL ITEMS
        // =========================================================

        private void loadCategory(String category) {

            if (!loadedCategories.add(category)) {
                return;
            }

            FlowPane row = categoryRows.get(category);
            if (row == null) {
                return;
            }

            row.getChildren().setAll(mutedLabel("Loading…"));

            Thread worker = new Thread(() -> {

                User user = User.current();

                Set<String> owned = user == null
                        ? Set.of()
                        : ShopInventory.ownedKeys(user.getId());

                List<CharacterAssets.AssetItem> items =
                        itemsForCategory(category);

                Platform.runLater(() -> {
                    row.getChildren().clear();
                    List<CharacterAssets.AssetItem> forSale = new ArrayList<>();
                    for (CharacterAssets.AssetItem item : items) {
                        if (owned.contains(item.relativeKey())) {
                            continue;
                        }
                        forSale.add(item);
                    }
                    if (forSale.isEmpty()) {
                        row.getChildren().add(mutedLabel("Nothing for sale."));
                        return;
                    }
                    for (CharacterAssets.AssetItem item : forSale) {
                        row.getChildren().add(itemTile(item, false));
                    }
                });

            }, "afterclass-shop-" + category);

            worker.setDaemon(true);
            worker.start();
        }

        // =========================================================
        // SELECT INDIVIDUAL ITEM
        // =========================================================

        private void selectIndividual(
                CharacterAssets.AssetItem item,
                StackPane tile
        ) {

            if (item == null) {
                return;
            }

            selectedIndividual = item;

            if (selectedIndividualTile != null && selectedIndividualTile != tile) {
                styleTileBorder(selectedIndividualTile, false);
            }

            selectedIndividualTile = tile;

            if (tile != null) {
                styleTileBorder(tile, true);
            }

            previewOverrides.clear();
            previewOverrides.put(item.part(), item.path());

            redrawPreview();
        }

        // =========================================================
        // CLEAR PREVIEW
        // =========================================================

        private void clearPreview() {

            previewOverrides.clear();
            selectedIndividual = null;

            if (selectedIndividualTile != null) {
                styleTileBorder(selectedIndividualTile, false);
                selectedIndividualTile = null;
            }

            redrawPreview();
        }

        // =========================================================
        // BUY INDIVIDUAL ITEM
        // =========================================================

        private void buySelectedIndividual() {

            User user = User.current();

            if (user == null || selectedIndividual == null) {
                UiTheme.warn("Shop", "Choose an item first.");
                return;
            }

            CharacterAssets.AssetItem bought = selectedIndividual;

            String message = ShopInventory.buyIndividual(
                    user.getId(),
                    selectedIndividual
            );

            if (message.startsWith("Purchased")) {
                AudioManager manager = AudioManager.shared();
                if (manager != null) {
                    manager.playPurchaseSuccess();
                }
                applyIndividual(bought);

                refreshAll();

                if (sideCharacter != null) {
                    sideCharacter.reload();
                }

            } else {
                UiTheme.warn("Shop", message);
                refreshPoints();
            }
        }

        // =========================================================
        // APPLY INDIVIDUAL ITEM
        // =========================================================

        private void applyIndividual(
                CharacterAssets.AssetItem item
        ) {

            CharacterLook.setPart(
                    item.part(),
                    item.fileName()
            );

            CharacterLook.saveForCurrentUser();

            redrawPreview();
        }

        // =========================================================
        // INDIVIDUAL ITEM TILE
        // =========================================================

        private StackPane itemTile(
                CharacterAssets.AssetItem item,
                boolean owned
        ) {
            owned = owned || item.free();
            ImageView image = new ImageView(thumbnail(item.path()));
            image.setFitWidth(PART_TILE_IMG_W);
            image.setFitHeight(PART_TILE_IMG_H);
            image.setPreserveRatio(true);
            image.setSmooth(true);

            StackPane imageCard = new StackPane(image);
            imageCard.setAlignment(Pos.CENTER);
            imageCard.setPrefSize(PART_TILE_W, PART_TILE_H);
            imageCard.setMinSize(PART_TILE_W, PART_TILE_H);
            imageCard.setMaxSize(PART_TILE_W, PART_TILE_H);
            styleTileBorder(imageCard, false);

            String priceText = CharacterAssets.INDIVIDUAL_PRICE + " pts";
            Label price = new Label(priceText);
            price.getStyleClass().add("shop-item-price");
            price.setFont(Font.font("Arial", FontWeight.BOLD, 10));

            VBox cell = new VBox(3, imageCard, price);
            cell.setAlignment(Pos.TOP_CENTER);
            cell.setMaxWidth(PART_TILE_W);

            StackPane tile = new StackPane(cell);
            tile.setUserData("item");
            Tooltip.install(tile, new Tooltip(item.label() + " · " + priceText));
            tile.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY) {
                    selectIndividual(item, imageCard);
                }
            });
            return tile;
        }

        private void styleTileBorder(StackPane tile, boolean selected) {
            tile.setStyle(shopPieceTileStyle(selected));
        }

        private static String shopPieceTileStyle(boolean selected) {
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

        // =========================================================
        // CHARACTER PREVIEW RENDERING
        // =========================================================

        private void redrawPreview() {

            GraphicsContext g =
                    previewCanvas.getGraphicsContext2D();

            double w = previewCanvas.getWidth();
            double h = previewCanvas.getHeight();

            g.clearRect(0, 0, w, h);

            // Keep the canvas transparent so the classroom
            // background remains visible.

            Image base = readImage(baseFile());

            if (base == null) {

                g.setFill(Color.GRAY);
                g.fillText("No character base", 24, 40);

                return;
            }

            if (base.getProgress() < 1
                    || base.getWidth() <= 0) {

                g.setFill(Color.GRAY);
                g.fillText("Loading preview…", 24, 40);

                return;
            }

            double availableWidth = w - 24;
            double availableHeight = h - 24;

            double scale = Math.min(
                    availableWidth / base.getWidth(),
                    availableHeight / base.getHeight()
            );
            scale *= 0.95;

            double width = Math.max(
                    1,
                    base.getWidth() * scale
            );

            double height = Math.max(
                    1,
                    base.getHeight() * scale
            );

            double x = (w - width) / 2;
            double y = (h - height) / 2;

            g.drawImage(
                    base,
                    x,
                    y,
                    width,
                    height
            );

            User user = User.current();

            Map<String, String> equipped = CharacterLook.parts();

            for (String part : PAINT_ORDER) {

                Path layerPath = previewOverrides.get(part);

                if (layerPath == null) {

                    String fileName = equipped.getOrDefault(
                            part,
                            ""
                    );

                    if (fileName == null
                            || fileName.isBlank()
                            || user == null) {
                        continue;
                    }

                    layerPath = CharacterAssets.resolveEquippableFile(
                            part,
                            fileName,
                            user.getId()
                    );
                }

                Image layer = readImage(layerPath);

                if (layer != null
                        && layer.getProgress() >= 1
                        && layer.getWidth() > 0
                        && !layer.isError()) {

                    drawPart(
                            g,
                            layer,
                            x,
                            y,
                            width,
                            height,
                            SLOTS.get(part)
                    );
                }
            }
        }

        // =========================================================
        // DRAW CHARACTER PART
        // =========================================================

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

                g.drawImage(
                        layer,
                        x,
                        y,
                        width,
                        height
                );

                return;
            }

            double slotX = x + slot.x() * width;
            double slotY = y + slot.y() * height;

            double slotW = Math.max(
                    1,
                    slot.w() * width
            );

            double slotH = Math.max(
                    1,
                    slot.h() * height
            );

            double fit = Math.min(
                    slotW / layer.getWidth(),
                    slotH / layer.getHeight()
            );

            double drawW = Math.max(
                    1,
                    layer.getWidth() * fit
            );

            double drawH = Math.max(
                    1,
                    layer.getHeight() * fit
            );

            double drawX = slotX + (slotW - drawW) / 2;
            double drawY = slotY + (slotH - drawH) / 2;

            g.drawImage(
                    layer,
                    drawX,
                    drawY,
                    drawW,
                    drawH
            );
        }

        // =========================================================
        // CATEGORY ITEM LIST
        // =========================================================

        private List<CharacterAssets.AssetItem> itemsForCategory(String category) {
            return CharacterAssets.listPaidIndividuals(category);
        }

        // =========================================================
        // THUMBNAIL CACHE
        // =========================================================

        private Image thumbnail(Path file) {
            if (thumbCache.containsKey(file)) {
                return thumbCache.get(file);
            }
            Image result;
            try {
                Image source = new Image(file.toUri().toString(), 256, 256, true, true, false);
                result = source.isError() ? new WritableImage(1, 1) : cropToContent(source);
            } catch (RuntimeException ex) {
                result = new WritableImage(1, 1);
            }
            thumbCache.put(file, result);
            return result;
        }

        /** Matches CharacterCustomizerPage — trims transparent padding so assets fill the tile. */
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
                        minX = Math.min(minX, x);
                        minY = Math.min(minY, y);
                        maxX = Math.max(maxX, x);
                        maxY = Math.max(maxY, y);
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

        // =========================================================
        // IMAGE CACHE
        // =========================================================

        private Image readImage(Path path) {

            if (path == null || !Files.exists(path)) {
                return null;
            }

            if (imageCache.containsKey(path)) {
                return imageCache.get(path);
            }

            Image image = new Image(
                    path.toUri().toString(),
                    480,
                    720,
                    true,
                    true,
                    true
            );

            imageCache.put(path, image);

            image.progressProperty().addListener(
                    (obs, oldValue, progress) -> {

                        if (progress.doubleValue() >= 1.0
                                && !image.isError()) {

                            Platform.runLater(
                                    this::redrawPreview
                            );
                        }
                    }
            );

            return image;
        }

        // =========================================================
        // BASE CHARACTER FILE
        // =========================================================

        private Path baseFile() {

            Path root = CharacterAssets.root();

            for (String name : new String[]{
                    "base.png",
                    "base.jpg",
                    "base.jpeg"
            }) {

                Path path = root.resolve(name);

                if (Files.exists(path)) {
                    return path;
                }
            }

            return null;
        }
    }

    // =============================================================
    // TEXT HELPERS
    // =============================================================

    private static String capitalize(String word) {
        return Character.toUpperCase(word.charAt(0)) + word.substring(1);
    }

    private static String partLabel(String part) {
        if (part.equals("hand") || part.equals("body")) {
            return "Accessory (" + capitalize(part) + ")";
        }
        return capitalize(part);
    }

    private static Label mutedLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("shop-accent-text");
        label.setStyle("-fx-font-size: 12px;");
        label.setWrapText(true);
        return label;
    }

    private record ShopTabGroup(String id, String title, String... parts) {
    }

    private record ShopTabPage(String id, Button tab, Node body) {
    }

    private static Button shopTabButton(String id, String label, boolean selected) {
        Button button = new Button();
        button.setGraphic(shopTabIcon(id));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().addAll("scene-hub-tab", "scene-hub-tab-compact", "customizer-tab-icon");
        updateShopTabSelected(button, selected);
        Tooltip.install(button, new Tooltip(label));
        return button;
    }

    private static void updateShopTabSelected(Button tab, boolean selected) {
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

    private static final Color TAB_ICON = Color.web("#F7F0E6");

    private static Node shopTabIcon(String id) {
        Group shapes = new Group();
        switch (id) {
            case "face" -> {
                Circle head = new Circle(11, 11, 9);
                head.setFill(Color.TRANSPARENT);
                head.setStroke(TAB_ICON);
                head.setStrokeWidth(1.5);
                Circle eyeL = new Circle(8, 10, 1.3);
                eyeL.setFill(TAB_ICON);
                Circle eyeR = new Circle(14, 10, 1.3);
                eyeR.setFill(TAB_ICON);
                SVGPath mouth = new SVGPath();
                mouth.setContent("M 8 14 Q 11 16.5 14 14");
                mouth.setFill(null);
                mouth.setStroke(TAB_ICON);
                mouth.setStrokeWidth(1.3);
                shapes.getChildren().addAll(head, eyeL, eyeR, mouth);
            }
            case "shirt" -> {
                SVGPath path = new SVGPath();
                path.setContent("M 5 4 L 9 4 L 11 7 L 13 4 L 17 4 L 19 8 V 19 H 5 Z");
                path.setFill(TAB_ICON);
                shapes.getChildren().add(path);
            }
            case "pants" -> {
                SVGPath path = new SVGPath();
                path.setContent("M 6 5 H 18 V 9 H 14 V 19 H 11 V 9 H 7 V 19 H 4 V 9 H 6 Z");
                path.setFill(TAB_ICON);
                shapes.getChildren().add(path);
            }
            case "shoes" -> {
                SVGPath path = new SVGPath();
                path.setContent("M 3 13 H 10 V 17 Q 11 19 13 19 H 15 Q 17 19 18 17 V 13 H 21 V 15 Q 21 19 16 19 H 8 Q 3 19 3 15 Z");
                path.setFill(TAB_ICON);
                shapes.getChildren().add(path);
            }
            case "extra" -> {
                SVGPath path = new SVGPath();
                path.setContent("M 11 2 L 12.5 7.5 L 18 7.5 L 13.5 11 L 15 17 L 11 13.5 L 7 17 L 8.5 11 L 4 7.5 L 9.5 7.5 Z");
                path.setFill(TAB_ICON);
                shapes.getChildren().add(path);
            }
            default -> {
                Label text = new Label("?");
                text.setTextFill(TAB_ICON);
                shapes.getChildren().add(text);
            }
        }
        shapes.setScaleX(2.0);
        shapes.setScaleY(2.0);
        StackPane box = new StackPane(shapes);
        box.setMinSize(48, 44);
        box.setMaxSize(48, 44);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    // =============================================================
    // CHARACTER PART POSITIONING
    // =============================================================

    private record Slot(
            double x,
            double y,
            double w,
            double h
    ) {
    }
}