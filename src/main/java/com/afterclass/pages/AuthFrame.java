package com.afterclass.pages;

import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;

/** Shared two-column auth layout: large logo on the left, a fixed panel on the right. */
final class AuthFrame {

    private static final double CARD_WIDTH = 400;
    private static final double CARD_SLOT_VERTICAL_PAD = 32;

    private AuthFrame() {
    }

    static ImageView logo(Image image) {
        ImageView logo = new ImageView(image);
        logo.setPreserveRatio(true);
        logo.setFitWidth(580 * 1.5);
        return logo;
    }

    /**
     * @param fixedCardHeight when non-null, card uses the same fixed height as login (528);
     *                          when null, the card hugs its content and is centered (sign up / forgot)
     */
    static Parent columns(ImageView logo, VBox panel, Double fixedCardHeight) {
        applyCardWidth(panel, fixedCardHeight);

        StackPane logoSlot = new StackPane(logo);
        logoSlot.setAlignment(Pos.CENTER);
        logoSlot.setMouseTransparent(true);
        logoSlot.setMinWidth(0);
        logoSlot.setPrefWidth(0);
        logoSlot.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        logoSlot.layoutBoundsProperty().addListener((obs, previous, bounds) ->
                logoSlot.setClip(new Rectangle(Math.max(0, bounds.getWidth()), Math.max(0, bounds.getHeight()))));
        HBox.setHgrow(logoSlot, Priority.ALWAYS);

        Region topSpacer = new Region();
        Region bottomSpacer = new Region();
        VBox.setVgrow(topSpacer, Priority.ALWAYS);
        VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

        VBox cardColumn = new VBox(topSpacer, panel, bottomSpacer);
        cardColumn.setAlignment(Pos.CENTER);
        cardColumn.setFillWidth(false);
        cardColumn.setMinWidth(416);
        cardColumn.setPrefWidth(416);
        cardColumn.setMaxWidth(416);
        cardColumn.setPadding(new Insets(14, 0, 18, 0));

        ScrollPane scroll = new ScrollPane(cardColumn);
        scroll.getStyleClass().add("auth-scroll");
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(false);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMinWidth(416);
        scroll.setPrefWidth(416);
        scroll.setMaxWidth(416);
        scroll.setPannable(false);
        scroll.setMaxHeight(Double.MAX_VALUE);
        scroll.setStyle("-fx-background-color: transparent; -fx-background: transparent;");

        cardColumn.minHeightProperty().bind(
                Bindings.max(
                        scroll.heightProperty().subtract(CARD_SLOT_VERTICAL_PAD),
                        panel.heightProperty().add(CARD_SLOT_VERTICAL_PAD)));

        scroll.viewportBoundsProperty().addListener((obs, was, viewport) -> {
            double needed = panel.getHeight() + CARD_SLOT_VERTICAL_PAD;
            boolean overflows = needed > viewport.getHeight() + 2;
            scroll.setVbarPolicy(
                    overflows
                            ? ScrollPane.ScrollBarPolicy.AS_NEEDED
                            : ScrollPane.ScrollBarPolicy.NEVER);
        });

        HBox page = new HBox(12, logoSlot, scroll);
        page.setAlignment(Pos.CENTER_LEFT);
        page.setPadding(new Insets(8, 40, 14, 28));
        page.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);

        AuthAnimations.playColumnEntrance(logo, panel);
        return page;
    }

    private static void applyCardWidth(VBox panel, Double fixedCardHeight) {
        panel.setMinWidth(CARD_WIDTH);
        panel.setPrefWidth(CARD_WIDTH);
        panel.setMaxWidth(CARD_WIDTH);
        if (fixedCardHeight != null) {
            panel.setMinHeight(fixedCardHeight);
            panel.setPrefHeight(fixedCardHeight);
            panel.setMaxHeight(fixedCardHeight);
        }
    }
}