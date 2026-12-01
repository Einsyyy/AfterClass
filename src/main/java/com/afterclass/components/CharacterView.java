package com.afterclass.components;

import com.afterclass.CharacterAssets;
import com.afterclass.CharacterLook;
import com.afterclass.User;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/** Left-side character preview using the user's equipped look. */
public final class CharacterView extends StackPane {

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

    private final Path root = Path.of(System.getProperty("user.dir"), "assets", "character");
    private final Canvas canvas = new Canvas(240, 480);
    private final Map<Path, Image> cache = new LinkedHashMap<>();
    private Image base;

    public CharacterView() {
        setPrefWidth(240);
        setMinWidth(180);
        setStyle("-fx-background-color: #ECF0F5; -fx-padding: 12;");
        getChildren().add(canvas);
        widthProperty().addListener((o, a, b) -> redraw());
        heightProperty().addListener((o, a, b) -> redraw());
        canvas.widthProperty().bind(widthProperty().subtract(24));
        canvas.heightProperty().bind(heightProperty().subtract(24));
        reload();
    }

    private boolean sceneBackground;
    private boolean bustPortrait;
    private boolean dashboardPortrait;
    private boolean pvpHubPortrait;

    private Map<String, String> equippedPartsOverride;
    private int renderUserId = -1;

    public void useSceneBackground() {
        sceneBackground = true;
        setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        canvas.widthProperty().unbind();
        canvas.heightProperty().unbind();
        canvas.widthProperty().bind(widthProperty());
        canvas.heightProperty().bind(heightProperty());
        redraw();
    }

    /**
     * Portion of the full sprite height kept visible (head through upper shirt).
     * Derived from equip slots: shirt begins near ~25% from the sprite top.
     */
    private static final double BUST_VISIBLE_HEIGHT_FRACTION = 0.46;
    private static final double DASHBOARD_BUST_VISIBLE_HEIGHT_FRACTION = 0.54;
    private static final double PVP_HUB_BUST_VISIBLE_HEIGHT_FRACTION = 0.50;
    private static final double DASHBOARD_PORTRAIT_SCALE_BOOST = 1.8;
    /** Horizontal nudge so the bust sits toward the screen edge, not over the panel. */
    private static final double DASHBOARD_PORTRAIT_LEFT_SHIFT = 0.40;
    private static final double PVP_HUB_LEFT_SHIFT = 0.06;

    /**
     * Large chest-up portrait for the Dashboard — uses equipped look, anchored in a wide left column.
     */
    public void useDashboardPortrait() {
        pvpHubPortrait = false;
        dashboardPortrait = true;
        bustPortrait = true;
        useSceneBackground();
        setMinWidth(220);
        setPrefWidth(460);
        setMaxWidth(Double.MAX_VALUE);
        setMinHeight(320);
        setPrefHeight(520);
        setMaxHeight(Double.MAX_VALUE);
        getStyleClass().add("character-dashboard-portrait");
        redraw();
    }

    /**
     * Moderate chest-up portrait for PvP hub screens (Create / Join / landing).
     * Bottom-anchored, no dashboard scale boost — complements the panel without dominating.
     */
    public void usePvpHubPortrait() {
        pvpHubPortrait = true;
        dashboardPortrait = false;
        bustPortrait = true;
        useSceneBackground();
        setMinWidth(168);
        setPrefWidth(210);
        setMaxWidth(240);
        setMinHeight(200);
        setPrefHeight(268);
        setMaxHeight(300);
        getStyleClass().remove("character-dashboard-portrait");
        getStyleClass().remove("character-bust-portrait");
        getStyleClass().add("character-pvp-hub-portrait");
        redraw();
    }

    /** Head-and-shoulders portrait for PvP hubs — fits inside the view, clipped cleanly. */
    public void useBustPortrait() {
        pvpHubPortrait = false;
        dashboardPortrait = false;
        bustPortrait = true;
        useSceneBackground();
        setMinWidth(176);
        setPrefWidth(192);
        setMaxWidth(192);
        setMinHeight(232);
        setPrefHeight(256);
        setMaxHeight(256);
        getStyleClass().add("character-bust-portrait");
        redraw();
    }

    /** Compact bust for horizontal PvP player banners. */
    public void useBannerPortrait() {
        pvpHubPortrait = false;
        dashboardPortrait = false;
        bustPortrait = true;
        useSceneBackground();
        setMinWidth(72);
        setPrefWidth(84);
        setMaxWidth(88);
        setMinHeight(76);
        setPrefHeight(84);
        setMaxHeight(88);
        getStyleClass().add("character-banner-portrait");
        redraw();
    }

    public void setEquippedUser(int userId) {
        renderUserId = userId;
        equippedPartsOverride = CharacterLook.partsForUser(userId);
        cache.clear();
        redraw();
    }

    public void clearEquippedUserOverride() {
        renderUserId = -1;
        equippedPartsOverride = null;
        cache.clear();
        redraw();
    }

    public void reload() {
        cache.clear();
        base = read(baseFile());
        redraw();
    }

    private void redraw() {
        GraphicsContext g = canvas.getGraphicsContext2D();
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        g.clearRect(0, 0, w, h);
        if (!sceneBackground) {
            g.setFill(Color.web("#ECF0F5"));
            g.fillRect(0, 0, w, h);
        }
        if (base == null) {
            g.setFill(Color.GRAY);
            g.fillText("No character", 24, 40);
            return;
        }
        double pad = dashboardPortrait ? 0 : (bustPortrait ? 6 : 0);
        double availW = Math.max(1, w - pad * 2);
        double availH = Math.max(1, h - pad * 2);

        double scale;
        double x;
        double y;
        if (bustPortrait) {
            double bustFraction = dashboardPortrait
                    ? DASHBOARD_BUST_VISIBLE_HEIGHT_FRACTION
                    : pvpHubPortrait
                            ? PVP_HUB_BUST_VISIBLE_HEIGHT_FRACTION
                            : BUST_VISIBLE_HEIGHT_FRACTION;
            double scaleW = availW / base.getWidth();
            double scaleH = availH / (base.getHeight() * bustFraction);
            scale = Math.min(scaleW, scaleH);
            if (dashboardPortrait) {
                scale *= DASHBOARD_PORTRAIT_SCALE_BOOST;
            }
            double width = Math.max(1, base.getWidth() * scale);
            double height = Math.max(1, base.getHeight() * scale);
            if (dashboardPortrait) {
                x = pad - availW * DASHBOARD_PORTRAIT_LEFT_SHIFT;
                y = pad + availH - height * bustFraction;
            } else if (pvpHubPortrait) {
                x = pad + availW * PVP_HUB_LEFT_SHIFT;
                y = pad + availH - height * bustFraction;
            } else {
                x = pad + (availW - width) / 2;
                y = pad + availH - height * bustFraction;
            }
            g.save();
            g.beginPath();
            g.rect(pad, pad, availW, availH);
            g.clip();
            paintCharacter(g, x, y, width, height);
            g.restore();
            return;
        }

        scale = Math.min(availW / base.getWidth(), availH / base.getHeight());
        double width = Math.max(1, base.getWidth() * scale);
        double height = Math.max(1, base.getHeight() * scale);
        x = pad + (availW - width) / 2;
        y = pad + (availH - height) / 2;
        paintCharacter(g, x, y, width, height);
    }

    private void paintCharacter(GraphicsContext g, double x, double y, double width, double height) {
        g.drawImage(base, x, y, width, height);
        Map<String, String> parts = equippedPartsOverride != null
                ? equippedPartsOverride
                : CharacterLook.parts();
        User user = User.current();
        int ownerId = renderUserId >= 0
                ? renderUserId
                : user == null ? -1 : user.getId();
        java.util.Set<String> owned = ownerId < 0
                ? java.util.Set.of()
                : com.afterclass.ShopInventory.ownedKeys(ownerId);
        for (String part : PAINT_ORDER) {
            String fileName = parts.getOrDefault(part, "");
            if (fileName == null || fileName.isBlank()) {
                continue;
            }
            Path layerPath;
            if (ownerId >= 0) {
                layerPath = CharacterAssets.resolveEquippableFile(part, fileName, owned);
            } else {
                layerPath = CharacterAssets.freePart(part).resolve(fileName);
                if (!Files.exists(layerPath)) {
                    layerPath = null;
                }
            }
            Image layer = read(layerPath);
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
        double slotX = x + slot.x * width;
        double slotY = y + slot.y * height;
        double slotW = Math.max(1, slot.w * width);
        double slotH = Math.max(1, slot.h * height);
        g.drawImage(layer, slotX, slotY, slotW, slotH);
    }

    private Path baseFile() {
        Path preferred = root.resolve("base.png");
        if (Files.exists(preferred)) {
            return preferred;
        }
        Path alt = root.resolve("base.jpg");
        return Files.exists(alt) ? alt : preferred;
    }

    private Image read(Path path) {
        if (path == null || !Files.exists(path)) {
            return null;
        }
        Image cached = cache.get(path);
        if (cached != null) {
            return cached;
        }
        // Decode off the UI thread. A full PNG decode here was freezing the window.
        Image image = new Image(path.toUri().toString(), 480, 720, true, true, true);
        cache.put(path, image);
        image.progressProperty().addListener((obs, oldValue, progress) -> {
            if (progress.doubleValue() >= 1.0 && !image.isError()) {
                javafx.application.Platform.runLater(this::redraw);
            }
        });
        return image;
    }

    private record Slot(double x, double y, double w, double h) {
    }
}
