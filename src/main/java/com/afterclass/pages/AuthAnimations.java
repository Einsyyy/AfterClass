package com.afterclass.pages;

import javafx.animation.FadeTransition;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.SequentialTransition;
import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextInputControl;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** Lightweight auth screen transitions (opacity + translate only). */
public final class AuthAnimations {

    private static final Color GOLD = Color.web("#C6A15B");
    private AuthAnimations() {
    }

    public static void playColumnEntrance(ImageView logo, VBox panel) {
        panel.setOpacity(0);
        panel.setTranslateY(14);
        logo.setOpacity(0);
        logo.setTranslateX(-10);

        FadeTransition panelFade = new FadeTransition(Duration.millis(320), panel);
        panelFade.setFromValue(0);
        panelFade.setToValue(1);

        TranslateTransition panelSlide = new TranslateTransition(Duration.millis(320), panel);
        panelSlide.setFromY(14);
        panelSlide.setToY(0);

        FadeTransition logoFade = new FadeTransition(Duration.millis(400), logo);
        logoFade.setFromValue(0);
        logoFade.setToValue(1);

        TranslateTransition logoSlide = new TranslateTransition(Duration.millis(400), logo);
        logoSlide.setFromX(-10);
        logoSlide.setToX(0);

        ParallelTransition enter = new ParallelTransition(
                new ParallelTransition(panelFade, panelSlide),
                new ParallelTransition(logoFade, logoSlide));
        Platform.runLater(enter::play);
    }

    public static void playPageSwap(javafx.scene.Parent page, double fromX) {
        page.setOpacity(0);
        page.setTranslateX(fromX);

        FadeTransition fade = new FadeTransition(Duration.millis(260), page);
        fade.setFromValue(0);
        fade.setToValue(1);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), page);
        slide.setFromX(fromX);
        slide.setToX(0);

        new ParallelTransition(fade, slide).play();
    }

    public static void revealMessage(Label label, boolean success) {
        label.setOpacity(0);
        label.setTranslateX(0);
        FadeTransition fade = new FadeTransition(Duration.millis(200), label);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
        if (!success) {
            Platform.runLater(() -> shake(label));
        }
    }

  /** @deprecated use {@link #revealMessage(Label, boolean)} */
    public static void revealMessage(Label label) {
        revealMessage(label, true);
    }

    public static void wireAuthFields(TextInputControl... fields) {
        DropShadow glow = new DropShadow();
        glow.setColor(Color.color(GOLD.getRed(), GOLD.getGreen(), GOLD.getBlue(), 0.38));
        glow.setRadius(10);
        glow.setSpread(0.04);
        glow.setOffsetY(1);

        for (TextInputControl field : fields) {
            field.focusedProperty().addListener((obs, wasFocused, focused) -> {
                field.setEffect(focused ? glow : null);
            });
        }
    }

    public static void wirePrimaryButton(Button button) {
        button.setOnMouseEntered(e -> {
            if (!button.isDisabled()) {
                translateY(button, -1, 140);
            }
        });
        button.setOnMouseExited(e -> {
            translateY(button, 0, 140);
            button.setScaleX(1);
            button.setScaleY(1);
        });
        pressScale(button, 0.97);
    }

  /** @deprecated use {@link #wirePrimaryButton(Button)} */
    public static void addPrimaryPress(Button button) {
        wirePrimaryButton(button);
    }

    public static void wireSecondaryButton(Button button) {
        button.setOnMouseEntered(e -> {
            if (!button.isDisabled()) {
                translateY(button, -1, 130);
            }
        });
        button.setOnMouseExited(e -> {
            translateY(button, 0, 130);
            button.setScaleX(1);
            button.setScaleY(1);
        });
        pressScale(button, 0.96);
    }

    public static void wireTextLink(Button button) {
        String baseStyle = button.getStyle();
        button.setOnMouseEntered(e -> {
            if (!button.isDisabled()) {
                translateY(button, -1, 100);
                button.setUnderline(true);
            }
        });
        button.setOnMouseExited(e -> {
            translateY(button, 0, 100);
            button.setUnderline(false);
            button.setStyle(baseStyle);
        });
        pressScale(button, 0.98);
    }

    public static void wirePasswordEye(Button button) {
        button.setOnMouseEntered(e -> scaleTo(button, 1.1, 120));
        button.setOnMouseExited(e -> scaleTo(button, 1, 120));
        pressScale(button, 0.92);
    }

    public static void wireHeaderBrand(Button brand) {
        pressScale(brand, 0.98);
    }

    public static void addPillHover(Button button) {
        button.setOnMouseEntered(e -> {
            if (button.getStyleClass().contains("auth-nav-btn-header-inactive")) {
                scaleTo(button, 1.03, 140);
            }
        });
        button.setOnMouseExited(e -> {
            scaleTo(button, 1, 140);
        });
        pressScale(button, 0.97);
    }

    public static void wireLandingPlayNow(Button button) {
        button.setOnMouseEntered(e -> {
            if (!button.isDisabled()) {
                scaleTo(button, 1.04, 160);
            }
        });
        button.setOnMouseExited(e -> {
            scaleTo(button, 1, 160);
            button.setScaleX(1);
            button.setScaleY(1);
        });
        pressScale(button, 0.98);
    }

    private static void pressScale(Node node, double pressed) {
        node.setOnMousePressed(e -> {
            if (node instanceof Button b && b.isDisabled()) {
                return;
            }
            node.setScaleX(pressed);
            node.setScaleY(pressed);
        });
        node.setOnMouseReleased(e -> {
            node.setScaleX(1);
            node.setScaleY(1);
        });
    }

    private static void scaleTo(Node node, double to, long ms) {
        ScaleTransition scale = new ScaleTransition(Duration.millis(ms), node);
        scale.setToX(to);
        scale.setToY(to);
        scale.play();
    }

    private static void translateY(Node node, double to, long ms) {
        TranslateTransition slide = new TranslateTransition(Duration.millis(ms), node);
        slide.setToY(to);
        slide.play();
    }

    private static void shake(Node node) {
        TranslateTransition right = new TranslateTransition(Duration.millis(45), node);
        right.setFromX(0);
        right.setToX(5);
        TranslateTransition left = new TranslateTransition(Duration.millis(45), node);
        left.setFromX(5);
        left.setToX(-5);
        TranslateTransition center = new TranslateTransition(Duration.millis(45), node);
        center.setFromX(-5);
        center.setToX(0);
        new SequentialTransition(right, left, center).play();
    }

}