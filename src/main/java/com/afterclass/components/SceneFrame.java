package com.afterclass.components;

import com.afterclass.App;
import com.afterclass.PlayerSession;
import com.afterclass.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Classroom scene used by post-login hubs, matching shop and the customizer. */
public final class SceneFrame {

    private static Image cachedClassroomImage;
    private static final Map<String, Image> HUD_IMAGE_CACHE = new ConcurrentHashMap<>();

    private SceneFrame() {
    }

  /** Shared classroom artwork for hub screens (load once, reuse). */
    public static ImageView newClassroomBackgroundView() {
        ImageView background = new ImageView(sharedClassroomImage());
        background.setPreserveRatio(false);
        background.setSmooth(true);
        background.setMouseTransparent(true);
        return background;
    }

    private static Image sharedClassroomImage() {
        if (cachedClassroomImage != null) {
            return cachedClassroomImage;
        }
        var url = SceneFrame.class.getResource("/com/afterclass/images/classroom.jpg");
        if (url == null) {
            url = SceneFrame.class.getResource("/com/afterclass/images/class.jpeg");
        }
        if (url == null) {
            throw new IllegalStateException("classroom background image not found");
        }
        cachedClassroomImage = new Image(url.toExternalForm(), 1400, 900, false, true, true);
        return cachedClassroomImage;
    }

    public static Parent hub(String tabTitle, Node content) {
        return build(tabTitle, content, 480, false, extendedHudForTitle(tabTitle));
    }

    /** Dashboard hub with extended top HUD navigation. */
    public static Parent homeHub(Node content) {
        return build("Dashboard", content, 420, false, true, true);
    }

  /** Recommended dashboard-style panel widths (max right column). */
    public static final double DASHBOARD_PANEL_COMPACT = 520;
    public static final double DASHBOARD_PANEL_MEDIUM = 560;
    public static final double DASHBOARD_PANEL_FORM = 660;
    /** PvP create flow: slightly wider form column for readability at 1200px width. */
    public static final double PVP_PANEL_FORM = 680;

    /**
     * Dashboard layout: scene-level portrait, proportional right panel, floating section tab.
     *
     * @param maxPanelWidth cap for the right column (e.g. {@link #DASHBOARD_PANEL_COMPACT})
     * @param scrollable when true, the panel body scrolls vertically inside the cream card
     */
    public static Parent dashboardHub(String tabTitle, Node content, double maxPanelWidth, boolean scrollable) {
        return build(
                tabTitle,
                content,
                maxPanelWidth,
                false,
                extendedHudForTitle(tabTitle),
                true,
                maxPanelWidth,
                scrollable);
    }

    public static Parent dashboardHubCompact(String tabTitle, Node content) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_COMPACT, false);
    }

    public static Parent dashboardHubCompact(String tabTitle, Node content, boolean scrollable) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_COMPACT, scrollable);
    }

    public static Parent dashboardHubMedium(String tabTitle, Node content, boolean scrollable) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_MEDIUM, scrollable);
    }

    public static Parent dashboardHubForm(String tabTitle, Node content, boolean scrollable) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_FORM, scrollable);
    }

    /** PvP hub pages: dashboard panel proportions with constrained PvP portrait (not dashboard zoom). */
    public static Parent pvpDashboardHubCompact(String tabTitle, Node content) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_COMPACT, false);
    }

    public static Parent pvpDashboardHubCompact(String tabTitle, Node content, boolean scrollable) {
        return dashboardHub(tabTitle, content, DASHBOARD_PANEL_COMPACT, scrollable);
    }

    public static Parent pvpDashboardHubForm(Node content, boolean scrollable) {
        return dashboardHub("PvP", content, PVP_PANEL_FORM, scrollable);
    }

    public static Parent wrap(Node content) {
        return build(null, content, 520, false, false);
    }

    public static Parent wrapWide(Node content) {
        return build(null, content, 720, false, false);
    }

    public static Parent hubWide(String tabTitle, Node content) {
        return build(tabTitle, content, 720, false, extendedHudForTitle(tabTitle));
    }

    /** PvP hubs: classroom background, bust portrait, cream panel. */
    public static Parent pvpHub(String tabTitle, Node content) {
        return build(tabTitle, content, 480, true, extendedHudForTitle(tabTitle));
    }

    public static Parent pvpHubWide(String tabTitle, Node content) {
        return build(tabTitle, content, 680, true, extendedHudForTitle(tabTitle));
    }

    /**
     * Classroom background, extended HUD (PvP active), content centered — no portrait or panel tab.
     */
    public static Parent pvpCenterStage(Node centerContent) {
        return pvpArenaStage(centerContent, true, "PvP");
    }

    /** Full classroom arena (lobby): HUD on top, content fills center — no side portrait. */
    public static Parent pvpArena(Node centerContent) {
        return pvpArenaStage(centerContent, false, null);
    }

    private static Parent pvpArenaStage(Node centerContent, boolean extendedHudNav, String tabTitle) {
        if (centerContent instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
            VBox.setVgrow(region, Priority.ALWAYS);
        }

        BorderPane frame = new BorderPane();
        frame.getStyleClass().add("scene-hub-frame");
        frame.setTop(header(null, extendedHudNav, tabTitle));
        frame.setCenter(centerContent);
        frame.setPickOnBounds(false);

        StackPane root = new StackPane();
        ImageView background = classroomBackground();
        root.getChildren().addAll(background, frame);
        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());
        var css = SceneFrame.class.getResource("/com/afterclass/customizer.css");
        if (css != null) {
            root.getStylesheets().add(css.toExternalForm());
        }
        var pvpCss = SceneFrame.class.getResource("/com/afterclass/pvp.css");
        if (pvpCss != null) {
            root.getStylesheets().add(pvpCss.toExternalForm());
        }
        return root;
    }

    /** Solo workspace: classroom background, extended HUD, wide centered panel — no character portrait. */
    public static Parent soloWorkspace(Node content) {
        if (content instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            region.setMaxHeight(Double.MAX_VALUE);
            VBox.setVgrow(region, Priority.ALWAYS);
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        scroll.getStyleClass().addAll("customizer-scroll", "scene-hub-scroll", "solo-scroll");
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        VBox card = new VBox(scroll);
        card.getStyleClass().addAll("scene-hub-panel-card", "solo-panel-card");
        card.setPrefWidth(820);
        card.setMinWidth(480);
        card.setMaxWidth(820);
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Region padL = new Region();
        Region padR = new Region();
        HBox.setHgrow(padL, Priority.ALWAYS);
        HBox.setHgrow(padR, Priority.ALWAYS);

        HBox stage = new HBox(20, padL, card, padR);
        stage.getStyleClass().add("scene-hub-stage-solo");
        stage.setAlignment(Pos.CENTER);
        stage.setMaxHeight(Double.MAX_VALUE);

        card.prefWidthProperty().bind(
                javafx.beans.binding.Bindings.min(820, javafx.beans.binding.Bindings.multiply(
                        stage.widthProperty(), 0.9)));
        card.maxWidthProperty().bind(card.prefWidthProperty());
        card.minWidthProperty().bind(
                javafx.beans.binding.Bindings.min(card.prefWidthProperty(), 480));

        BorderPane frame = new BorderPane();
        frame.getStyleClass().add("scene-hub-frame");
        frame.setTop(header(null, true, "Solo"));
        frame.setCenter(stage);
        frame.setPickOnBounds(false);

        StackPane root = new StackPane();
        ImageView background = classroomBackground();
        root.getChildren().addAll(background, frame);
        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());

        var css = SceneFrame.class.getResource("/com/afterclass/customizer.css");
        if (css != null) {
            root.getStylesheets().add(css.toExternalForm());
        }
        var soloCss = SceneFrame.class.getResource("/com/afterclass/solo.css");
        if (soloCss != null) {
            root.getStylesheets().add(soloCss.toExternalForm());
        }
        return root;
    }

    private static Parent build(
            String tabTitle,
            Node content,
            double cardWidth,
            boolean pvpBust,
            boolean extendedHudNav) {
        return build(tabTitle, content, cardWidth, pvpBust, extendedHudNav, false);
    }

    private static Parent build(
            String tabTitle,
            Node content,
            double cardWidth,
            boolean pvpBust,
            boolean extendedHudNav,
            boolean dashboardPortrait) {
        return build(tabTitle, content, cardWidth, pvpBust, extendedHudNav, dashboardPortrait,
                DASHBOARD_PANEL_COMPACT, false);
    }

    private static Parent build(
            String tabTitle,
            Node content,
            double cardWidth,
            boolean pvpBust,
            boolean extendedHudNav,
            boolean dashboardPortrait,
            double dashboardMaxPanelWidth,
            boolean dashboardScrollable) {
        boolean pvpHubLayout = dashboardPortrait && isPvpHubTab(tabTitle);
        CharacterView character = new CharacterView();
        if (pvpBust) {
            character.useBustPortrait();
        } else if (pvpHubLayout) {
            character.usePvpHubPortrait();
        } else if (dashboardPortrait) {
            character.useDashboardPortrait();
        } else {
            character.useSceneBackground();
            character.setMinWidth(160);
            character.setPrefWidth(280);
            character.setMaxWidth(380);
            character.setMaxHeight(Double.MAX_VALUE);
        }
        StackPane characterSlot = new StackPane(character);
        characterSlot.setAlignment(Pos.CENTER);
        characterSlot.getStyleClass().add("scene-hub-character-slot");
        if (pvpBust) {
            characterSlot.getStyleClass().add("scene-hub-character-slot-bust");
        } else if (dashboardPortrait) {
            characterSlot.setAlignment(Pos.BOTTOM_LEFT);
            if (pvpHubLayout) {
                characterSlot.getStyleClass().add("scene-hub-character-slot-pvp-hub");
            } else {
                characterSlot.getStyleClass().add("scene-hub-character-slot-dashboard");
            }
            characterSlot.setMinHeight(0);
            characterSlot.setMaxHeight(Double.MAX_VALUE);
            if (pvpHubLayout) {
                character.prefWidthProperty().bind(
                        javafx.beans.binding.Bindings.min(240, characterSlot.widthProperty()));
                character.prefHeightProperty().bind(
                        javafx.beans.binding.Bindings.min(300, characterSlot.heightProperty()));
                character.maxWidthProperty().bind(character.prefWidthProperty());
                character.maxHeightProperty().bind(character.prefHeightProperty());
            } else {
                character.prefWidthProperty().bind(characterSlot.widthProperty());
                character.prefHeightProperty().bind(characterSlot.heightProperty());
                character.maxWidthProperty().bind(characterSlot.widthProperty());
                character.maxHeightProperty().bind(characterSlot.heightProperty());
            }
        } else {
            characterSlot.setAlignment(Pos.BOTTOM_CENTER);
            characterSlot.setMinHeight(220);
        }

        boolean dashboardSizedToContent = dashboardPortrait && !dashboardScrollable;

        if (content instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            if (dashboardSizedToContent) {
                region.setMaxHeight(Region.USE_PREF_SIZE);
            } else {
                region.setMaxHeight(Double.MAX_VALUE);
                if (!dashboardPortrait) {
                    VBox.setVgrow(region, Priority.ALWAYS);
                }
            }
        }

        Node panelBody;
        if (dashboardPortrait && dashboardScrollable) {
            ScrollPane scroll = new ScrollPane(content);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            scroll.getStyleClass().addAll(
                    "customizer-scroll", "scene-hub-scroll", "scene-hub-dashboard-scroll");
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            VBox.setVgrow(scroll, Priority.ALWAYS);
            panelBody = scroll;
        } else if (dashboardPortrait) {
            panelBody = content;
            if (content instanceof VBox dashboardBody) {
                dashboardBody.getStyleClass().add("dashboard-content-fit");
            }
        } else {
            ScrollPane scroll = new ScrollPane(content);
            scroll.setFitToWidth(true);
            scroll.setFitToHeight(true);
            scroll.getStyleClass().addAll("customizer-scroll", "scene-hub-scroll");
            scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
            VBox.setVgrow(scroll, Priority.ALWAYS);
            panelBody = scroll;
        }

        VBox card = new VBox(panelBody);
        card.getStyleClass().add("scene-hub-panel-card");
        if (dashboardPortrait) {
            card.getStyleClass().add("scene-hub-panel-card-dashboard");
            if (dashboardScrollable) {
                card.getStyleClass().add("scene-hub-panel-card-dashboard-scroll");
            }
        }
        if (pvpBust) {
            card.getStyleClass().add("pvp-panel-card");
        }
        card.setPrefWidth(cardWidth);
        card.setMinWidth(Math.min(340, cardWidth));
        card.setMaxWidth(cardWidth);
        if (dashboardSizedToContent) {
            card.setMaxHeight(Region.USE_PREF_SIZE);
            VBox.setVgrow(card, Priority.NEVER);
        } else if (dashboardPortrait && dashboardScrollable) {
            card.setMaxHeight(Double.MAX_VALUE);
            VBox.setVgrow(card, Priority.ALWAYS);
            VBox.setVgrow(panelBody, Priority.ALWAYS);
        } else if (dashboardPortrait) {
            card.setMaxHeight(Region.USE_PREF_SIZE);
            VBox.setVgrow(card, Priority.NEVER);
        } else {
            VBox.setVgrow(card, Priority.ALWAYS);
            VBox.setVgrow(panelBody, Priority.ALWAYS);
        }

        StackPane panelShell = floatingTitlePanel(card, tabTitle, dashboardSizedToContent);
        if (dashboardPortrait && dashboardScrollable) {
            panelShell.getStyleClass().add("scene-hub-panel-shell-scroll");
        }
        VBox right = new VBox(panelShell);
        right.getStyleClass().add("scene-hub-right");
        if (dashboardPortrait) {
            right.getStyleClass().add("scene-hub-right-dashboard");
            if (dashboardScrollable) {
                right.setAlignment(Pos.TOP_CENTER);
                VBox.setVgrow(panelShell, Priority.ALWAYS);
            } else {
                right.setAlignment(Pos.CENTER);
                VBox.setVgrow(panelShell, Priority.NEVER);
            }
        }
        if (pvpBust) {
            right.getStyleClass().add("pvp-panel-column");
        }
        if (!dashboardPortrait) {
            VBox.setVgrow(panelShell, Priority.ALWAYS);
        }

        Node stageLeft;
        Region dashboardStageSpacer = null;
        if (pvpBust) {
            VBox portraitColumn = new VBox(characterSlot);
            portraitColumn.setAlignment(Pos.CENTER);
            portraitColumn.getStyleClass().add("pvp-portrait-column");
            stageLeft = portraitColumn;
        } else if (dashboardPortrait) {
            dashboardStageSpacer = new Region();
            dashboardStageSpacer.setMinWidth(220);
            HBox.setHgrow(dashboardStageSpacer, Priority.SOMETIMES);
            stageLeft = dashboardStageSpacer;
        } else {
            stageLeft = characterSlot;
            HBox.setHgrow(characterSlot, Priority.ALWAYS);
        }

        HBox stage = new HBox(stageLeft, right);
        stage.getStyleClass().add("scene-hub-stage");
        if (pvpBust) {
            stage.getStyleClass().add("scene-hub-stage-pvp");
        } else if (dashboardPortrait) {
            stage.getStyleClass().add("scene-hub-stage-dashboard");
            stage.setSpacing(28);
            stage.setMaxHeight(Double.MAX_VALUE);
            double stageLeftFraction = pvpHubLayout ? 0.36 : 0.46;
            double stageRightFraction = pvpHubLayout ? 0.45 : 0.41;
            dashboardStageSpacer.prefWidthProperty().bind(
                    javafx.beans.binding.Bindings.multiply(stage.widthProperty(), stageLeftFraction));
            dashboardStageSpacer.maxWidthProperty().bind(dashboardStageSpacer.prefWidthProperty());
            right.prefWidthProperty().bind(
                    javafx.beans.binding.Bindings.multiply(stage.widthProperty(), stageRightFraction));
            right.minWidthProperty().bind(
                    javafx.beans.binding.Bindings.min(320, right.prefWidthProperty()));
            double panelMax = Math.max(DASHBOARD_PANEL_COMPACT, dashboardMaxPanelWidth);
            right.setMaxWidth(panelMax);
            card.prefWidthProperty().bind(right.prefWidthProperty());
            card.minWidthProperty().bind(right.minWidthProperty());
            card.maxWidthProperty().bind(right.prefWidthProperty());
            HBox.setHgrow(right, Priority.NEVER);
            if (dashboardScrollable) {
                VBox.setVgrow(stage, Priority.ALWAYS);
                VBox.setVgrow(right, Priority.ALWAYS);
            }
        }
        stage.setAlignment(Pos.CENTER);
        HBox.setHgrow(right, pvpBust ? Priority.ALWAYS : Priority.NEVER);
        if (!pvpBust && !dashboardPortrait) {
            HBox.setHgrow(characterSlot, Priority.ALWAYS);
        } else if (!dashboardPortrait) {
            HBox.setHgrow(stageLeft, Priority.NEVER);
        }

        BorderPane frame = new BorderPane();
        frame.getStyleClass().add("scene-hub-frame");
        if (dashboardPortrait) {
            frame.getStyleClass().add("scene-hub-frame-dashboard");
        }
        javafx.scene.layout.Region topHud = header(null, extendedHudNav, tabTitle);
        frame.setTop(topHud);
        frame.setCenter(stage);
        frame.setPickOnBounds(false);
        if (dashboardPortrait && dashboardScrollable) {
            frame.setMaxHeight(Double.MAX_VALUE);
            VBox.setVgrow(stage, Priority.ALWAYS);
        }

        StackPane root = new StackPane();
        ImageView background = classroomBackground();
        background.fitWidthProperty().bind(root.widthProperty());
        background.fitHeightProperty().bind(root.heightProperty());

        if (dashboardPortrait) {
            AnchorPane portraitLayer = new AnchorPane(characterSlot);
            portraitLayer.setPickOnBounds(false);
            portraitLayer.prefWidthProperty().bind(root.widthProperty());
            portraitLayer.prefHeightProperty().bind(root.heightProperty());
            portraitLayer.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

            if (pvpHubLayout) {
                AnchorPane.setBottomAnchor(characterSlot, 8.0);
                AnchorPane.setLeftAnchor(characterSlot, 16.0);
                characterSlot.prefWidthProperty().bind(
                        javafx.beans.binding.Bindings.min(228,
                                javafx.beans.binding.Bindings.multiply(root.widthProperty(), 0.21)));
                characterSlot.prefHeightProperty().bind(
                        javafx.beans.binding.Bindings.min(292,
                                javafx.beans.binding.Bindings.multiply(root.heightProperty(), 0.40)));
                characterSlot.maxWidthProperty().bind(characterSlot.prefWidthProperty());
                characterSlot.maxHeightProperty().bind(characterSlot.prefHeightProperty());
                characterSlot.minWidthProperty().bind(
                        javafx.beans.binding.Bindings.min(168, characterSlot.prefWidthProperty()));
                characterSlot.minHeightProperty().bind(
                        javafx.beans.binding.Bindings.min(200, characterSlot.prefHeightProperty()));
            } else {
                AnchorPane.setBottomAnchor(characterSlot, 0.0);
                AnchorPane.setLeftAnchor(characterSlot, 10.0);

                javafx.beans.binding.DoubleBinding portraitTop = javafx.beans.binding.Bindings.createDoubleBinding(
                        () -> {
                            double hudH = topHud.getBoundsInLocal().getHeight();
                            if (hudH <= 0) {
                                hudH = 76;
                            }
                            return frame.getPadding().getTop() + hudH;
                        },
                        frame.paddingProperty(),
                        topHud.boundsInLocalProperty());
                javafx.beans.binding.DoubleBinding portraitRight = javafx.beans.binding.Bindings.createDoubleBinding(
                        () -> Math.max(0, root.getWidth() * 0.54),
                        root.widthProperty());

                portraitTop.addListener((obs, oldV, newV) ->
                        AnchorPane.setTopAnchor(characterSlot, newV.doubleValue()));
                portraitRight.addListener((obs, oldV, newV) ->
                        AnchorPane.setRightAnchor(characterSlot, newV.doubleValue()));
                AnchorPane.setTopAnchor(characterSlot, portraitTop.get());
                AnchorPane.setRightAnchor(characterSlot, portraitRight.get());
            }

            root.getChildren().addAll(background, portraitLayer, frame);
        } else {
            root.getChildren().addAll(background, frame);
        }

        var css = SceneFrame.class.getResource("/com/afterclass/customizer.css");
        if (css != null) {
            root.getStylesheets().add(css.toExternalForm());
        }
        if (pvpBust) {
            var pvpCss = SceneFrame.class.getResource("/com/afterclass/pvp.css");
            if (pvpCss != null) {
                root.getStylesheets().add(pvpCss.toExternalForm());
            }
        }
        attachOptionalModeStylesheets(root, tabTitle, dashboardPortrait);
        return root;
    }

    private static void attachOptionalModeStylesheets(StackPane root, String tabTitle, boolean dashboardPortrait) {
        if (!dashboardPortrait || tabTitle == null || tabTitle.isBlank()) {
            return;
        }
        String text = tabTitle.toLowerCase();
        if (text.contains("solo")) {
            var soloCss = SceneFrame.class.getResource("/com/afterclass/solo.css");
            if (soloCss != null) {
                root.getStylesheets().add(soloCss.toExternalForm());
            }
        }
        if (text.contains("pvp")) {
            var pvpCss = SceneFrame.class.getResource("/com/afterclass/pvp.css");
            if (pvpCss != null) {
                root.getStylesheets().add(pvpCss.toExternalForm());
            }
        }
    }

    public static HBox header() {
        return header(null, false, (String) null);
    }

    public static HBox header(Label coinsLabel) {
        return header(coinsLabel, false, (String) null);
    }

    public static HBox header(Label coinsLabel, boolean extendedHudNav) {
        return header(coinsLabel, extendedHudNav, (String) null);
    }

    public static HBox header(Label coinsLabel, boolean extendedHudNav, String tabTitle) {
        return header(coinsLabel, extendedHudNav, navSectionForTabTitle(tabTitle));
    }

    private static HBox header(Label coinsLabel, boolean extendedHudNav, HudNavSection active) {
        User user = User.current();
        Label name = new Label(user == null ? "Student" : user.getUsername());
        name.getStyleClass().add("scene-hud-username");
        name.setFont(Font.font("Arial", FontWeight.BOLD, 16));

        HBox identity = new HBox(8, hudUserAvatar(), name);
        identity.getStyleClass().add("scene-hud-identity");
        identity.setAlignment(Pos.CENTER_LEFT);

        Label coins = coinsLabel == null ? new Label() : coinsLabel;
        coins.setText(PlayerSession.points() + " Coins");
        coins.getStyleClass().add("scene-hud-coins-value");
        coins.setFont(Font.font("Arial", FontWeight.BOLD, 13));

        HBox coinsChip = new HBox(6, hudCoinIcon(), coins);
        coinsChip.getStyleClass().add("scene-hud-coins");
        coinsChip.setAlignment(Pos.CENTER_LEFT);
        Tooltip.install(coinsChip, new Tooltip("Your coin balance"));

        Button home = hudIconButton("scene-hud-btn-home", hudNavGraphic("home logo.png", 20),
                "Dashboard", HudNavSection.DASHBOARD, active);
        home.setOnAction(e -> App.showDashboard());

        Button logout = hudIconButton("scene-hud-btn-logout", hudNavGraphic("logout logo.png", 20),
                "Logout", HudNavSection.NONE, active);
        logout.setOnAction(e -> App.promptSignOutOrExit());

        int hudGap = extendedHudNav ? 8 : 12;
        HBox hud = new HBox(hudGap, identity, hudDivider(), coinsChip, hudDivider(), home, logout);
        if (extendedHudNav) {
            Color historyStroke = Color.web("#F7F0E6");
            HBox navGroup = new HBox(5,
                    hudNavButton(hudNavGraphic("campaign logo.png", 22), "Campaign",
                            HudNavSection.CAMPAIGN, active, App::showCampaign),
                    hudNavButton(hudNavGraphic("solo logo.png", 22), "Solo",
                            HudNavSection.SOLO, active, App::showSolo),
                    hudNavButton(hudNavGraphic("pvp logo.png", 22), "PvP",
                            HudNavSection.PVP, active, App::showPvp),
                    hudNavButton(hudNavGraphic("customize logo.png", 22), "Customize",
                            HudNavSection.CUSTOMIZE, active, App::showCustomizer),
                    hudNavButton(hudNavGraphic("shop logo.png", 22), "Shop",
                            HudNavSection.SHOP, active, App::showShop),
                    hudNavButton(hudHistoryIcon(historyStroke), "Game History",
                            HudNavSection.HISTORY, active, App::showHistory));
            navGroup.getStyleClass().add("scene-hud-nav-group");
            navGroup.setAlignment(Pos.CENTER_LEFT);
            hud.getChildren().addAll(hudDivider(), navGroup);
        }
        hud.getStyleClass().add("scene-player-hud");
        if (extendedHudNav) {
            hud.getStyleClass().add("scene-player-hud-extended");
        }
        hud.setAlignment(Pos.CENTER_LEFT);

        HBox row = new HBox(hud);
        row.getStyleClass().add("scene-hub-header");
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private static Button hudNavButton(
            Node graphic,
            String tooltipText,
            HudNavSection section,
            HudNavSection active,
            Runnable action) {
        Button button = hudIconButton("scene-hud-btn-nav", graphic, tooltipText, section, active);
        button.setOnAction(e -> action.run());
        return button;
    }

    private static Region hudDivider() {
        Region divider = new Region();
        divider.getStyleClass().add("scene-hud-divider");
        return divider;
    }

    private static Button hudIconButton(
            String styleClass,
            Node graphic,
            String tooltipText,
            HudNavSection section,
            HudNavSection active) {
        Button button = new Button();
        button.setGraphic(graphic);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.getStyleClass().addAll("scene-hud-icon-btn", styleClass);
        if (section != HudNavSection.NONE) {
            button.getStyleClass().add(section.cssMarker);
        }
        if (section != HudNavSection.NONE && section == active) {
            button.getStyleClass().add("scene-hud-btn-active");
        }
        button.setFocusTraversable(false);
        Tooltip.install(button, new Tooltip(tooltipText));
        wireHudButtonHover(button);
        return button;
    }

    private static void wireHudButtonHover(Button button) {
        button.setOnMouseEntered(e -> {
            if (!button.getStyleClass().contains("scene-hud-btn-active")) {
                button.setScaleX(1.04);
                button.setScaleY(1.04);
            }
        });
        button.setOnMouseExited(e -> {
            if (!button.getStyleClass().contains("scene-hud-btn-active")) {
                button.setScaleX(1.0);
                button.setScaleY(1.0);
            } else {
                button.setScaleX(1.08);
                button.setScaleY(1.08);
            }
        });
    }

    private static StackPane hudNavGraphic(String filename, double fit) {
        ImageView view = new ImageView(loadHudImage(filename));
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(fit);
        view.setFitHeight(fit);
        view.setEffect(hudWhiteIconEffect());
        view.getStyleClass().add("scene-hud-nav-graphic");
        StackPane wrap = new StackPane(view);
        wrap.setAlignment(Pos.CENTER);
        wrap.getStyleClass().add("scene-hud-nav-graphic-wrap");
        return wrap;
    }

    /** HUD icon without the white monochrome treatment (e.g. whattodo.png). */
    private static StackPane hudNavGraphicNatural(String filename, double fit) {
        ImageView view = new ImageView(loadHudImage(filename));
        view.setPreserveRatio(true);
        view.setSmooth(true);
        view.setFitWidth(fit);
        view.setFitHeight(fit);
        view.getStyleClass().add("scene-hud-nav-graphic");
        StackPane wrap = new StackPane(view);
        wrap.setAlignment(Pos.CENTER);
        wrap.getStyleClass().add("scene-hud-nav-graphic-wrap");
        return wrap;
    }

    private static ColorAdjust hudWhiteIconEffect() {
        ColorAdjust adjust = new ColorAdjust();
        adjust.setSaturation(-1.0);
        adjust.setBrightness(0.42);
        adjust.setContrast(-0.15);
        return adjust;
    }

    private static boolean isPvpHubTab(String tabTitle) {
        if (tabTitle == null || tabTitle.isBlank()) {
            return false;
        }
        return tabTitle.toLowerCase().contains("pvp");
    }

    private static boolean extendedHudForTitle(String tabTitle) {
        return navSectionForTabTitle(tabTitle) != HudNavSection.NONE;
    }

    private static HudNavSection navSectionForTabTitle(String tabTitle) {
        if (tabTitle == null || tabTitle.isBlank()) {
            return HudNavSection.NONE;
        }
        String text = tabTitle.toLowerCase();
        if (text.contains("dashboard") || text.equals("home")) {
            return HudNavSection.DASHBOARD;
        }
        if (text.contains("academic") || text.contains("lesson") || text.contains("exam")
                || text.startsWith("campaign")) {
            return HudNavSection.CAMPAIGN;
        }
        if (text.contains("solo") || text.contains("quiz")) {
            return HudNavSection.SOLO;
        }
        if (text.contains("pvp") || text.contains("lobby")) {
            return HudNavSection.PVP;
        }
        if (text.contains("shop")) {
            return HudNavSection.SHOP;
        }
        if (text.contains("custom")) {
            return HudNavSection.CUSTOMIZE;
        }
        if (text.contains("history")) {
            return HudNavSection.HISTORY;
        }
        return HudNavSection.NONE;
    }

    private enum HudNavSection {
        DASHBOARD("scene-hud-mark-dashboard"),
        CAMPAIGN("scene-hud-mark-campaign"),
        SOLO("scene-hud-mark-solo"),
        PVP("scene-hud-mark-pvp"),
        SHOP("scene-hud-mark-shop"),
        CUSTOMIZE("scene-hud-mark-customize"),
        HISTORY("scene-hud-mark-history"),
        NONE("");

        private final String cssMarker;

        HudNavSection(String cssMarker) {
            this.cssMarker = cssMarker;
        }
    }

    private static Image loadHudImage(String filename) {
        return HUD_IMAGE_CACHE.computeIfAbsent(filename, key -> {
            var url = SceneFrame.class.getResource("/com/afterclass/images/" + key);
            if (url == null) {
                throw new IllegalStateException("HUD icon not found: " + key);
            }
            return new Image(url.toExternalForm(), 0, 0, true, false, true);
        });
    }

    private static StackPane hudUserAvatar() {
        Circle head = new Circle(0, -2, 4.5);
        head.setFill(Color.web("#F7F0E6"));
        SVGPath shoulders = new SVGPath();
        shoulders.setContent("M -8 12 Q 0 4 8 12");
        shoulders.setFill(null);
        shoulders.setStroke(Color.web("#F7F0E6"));
        shoulders.setStrokeWidth(2.2);
        Group icon = new Group(head, shoulders);
        StackPane avatar = new StackPane(icon);
        avatar.getStyleClass().add("scene-hud-avatar");
        avatar.setAlignment(Pos.CENTER);
        return avatar;
    }

    private static Group hudCoinIcon() {
        Circle coin = new Circle(9, 9, 8);
        coin.setFill(Color.web("#C6A15B"));
        coin.setStroke(Color.web("#3A2A22"));
        coin.setStrokeWidth(1.2);
        Circle shine = new Circle(6.5, 6, 2);
        shine.setFill(Color.web("#E7D6BD"));
        return new Group(coin, shine);
    }

    private static Group hudHistoryIcon(Color fill) {
        Circle ring = new Circle(10, 10, 7);
        ring.setFill(null);
        ring.setStroke(fill);
        ring.setStrokeWidth(1.4);
        SVGPath hand = new SVGPath();
        hand.setContent("M 10 10 V 6 M 10 10 L 13 12");
        hand.setFill(null);
        hand.setStroke(fill);
        hand.setStrokeWidth(1.4);
        return new Group(ring, hand);
    }

    private static ImageView classroomBackground() {
        return newClassroomBackgroundView();
    }

    public static String panel() {
        return "-fx-background-color: #F7F0E6;"
                + "-fx-background-radius: 24;"
                + "-fx-border-color: #3A2A22;"
                + "-fx-border-radius: 24;"
                + "-fx-border-width: 3;";
    }

    public static String innerCard() {
        return "-fx-background-color: #F7F0E6;"
                + "-fx-background-radius: 16;"
                + "-fx-border-color: #3A2A22;"
                + "-fx-border-radius: 16;"
                + "-fx-border-width: 2;";
    }

    public static Label sectionLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("scene-section-label");
        label.setFont(Font.font("Arial", FontWeight.EXTRA_BOLD, 14));
        return label;
    }

  /** Resolves tab titles passed to hubs into the visible floating panel label. */
    public static String floatingPanelTitle(String tabTitle) {
        if (tabTitle == null || tabTitle.isBlank()) {
            return tabTitle;
        }
        String trimmed = tabTitle.trim();
        if ("Academic".equalsIgnoreCase(trimmed)) {
            return "Campaign";
        }
        if (trimmed.toLowerCase().startsWith("customize")) {
            return "Customize";
        }
        return trimmed;
    }

    /** Non-interactive burgundy tab chip used on hub cream panels. */
    public static Button panelTitleTab(String text) {
        String visible = text == null ? "" : text.toUpperCase(java.util.Locale.ROOT);
        Button button = tabButton(visible, true, false);
        button.getStyleClass().add("scene-hub-tab-floating");
        return button;
    }

    /**
     * Wraps a hub panel with an upper-right floating title overlapping the top edge.
     */
    public static StackPane floatingTitlePanel(Node panel, String tabTitle) {
        return floatingTitlePanel(panel, tabTitle, false);
    }

    /**
     * @param sizedToContent when true (Dashboard), the panel height follows content instead of stretching.
     */
    public static StackPane floatingTitlePanel(Node panel, String tabTitle, boolean sizedToContent) {
        StackPane shell = new StackPane();
        shell.getStyleClass().add("scene-hub-panel-shell");
        if (sizedToContent) {
            shell.getStyleClass().add("scene-hub-panel-shell-fit");
        }
        shell.setMaxWidth(Double.MAX_VALUE);
        if (panel instanceof Region region) {
            region.setMaxWidth(Double.MAX_VALUE);
            if (sizedToContent) {
                region.setMaxHeight(Region.USE_PREF_SIZE);
            } else {
                region.setMaxHeight(Double.MAX_VALUE);
            }
        }
        shell.getChildren().add(panel);
        if (tabTitle != null && !tabTitle.isBlank()) {
            Button title = panelTitleTab(floatingPanelTitle(tabTitle));
            StackPane.setAlignment(title, Pos.TOP_RIGHT);
            double lift = sizedToContent ? -22 : -16;
            StackPane.setMargin(title, new Insets(lift, 14, 0, 0));
            shell.getChildren().add(title);
        }
        return shell;
    }

    public static Button tabButton(String text, boolean selected) {
        return tabButton(text, selected, true, false);
    }

    public static Button tabButton(String text, boolean selected, boolean interactive) {
        return tabButton(text, selected, interactive, false);
    }

    public static Button tabButton(String text, boolean selected, boolean interactive, boolean compact) {
        Button button = new Button(text);
        button.getStyleClass().add("scene-hub-tab");
        if (selected) {
            button.getStyleClass().add("scene-hub-tab-selected");
        }
        if (compact) {
            button.getStyleClass().add("scene-hub-tab-compact");
        }
        button.setFont(Font.font("Arial", FontWeight.BOLD, compact ? 13 : 14));
        button.setMouseTransparent(!interactive);
        button.setFocusTraversable(interactive);
        return button;
    }

    public static String tabStyle(boolean selected) {
        return tabStyle(selected, false);
    }

    public static String tabStyle(boolean selected, boolean compact) {
        return "-fx-background-color: " + (selected ? "#751C2B" : "#641725") + ";"
                + "-fx-text-fill: white;"
                + "-fx-font-weight: bold;"
                + "-fx-background-radius: 12 12 0 0;"
                + "-fx-cursor: hand;"
                + "-fx-padding: " + (compact ? "7 10 5 10" : "8 18 6 18") + ";";
    }

}
