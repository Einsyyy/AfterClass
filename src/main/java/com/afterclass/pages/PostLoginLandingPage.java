package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.components.UiSoundEffects;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

/** Post-login landing: full HOMESCREEN artwork + centered Play Now! button. */
public final class PostLoginLandingPage {

    private static final double SIZE_EPSILON = 1.5;

    private PostLoginLandingPage() {
    }

    public static Parent create() {
        Image homescreen = loadHomescreenImage();
        ImageView background = new ImageView(homescreen);
        background.setPreserveRatio(true);
        background.setSmooth(true);
        background.getStyleClass().add("landing-homescreen-bg");

        Button playNow = new Button("Play Now!");
        playNow.getStyleClass().add("landing-play-now");
        playNow.setOnAction(e -> {
            UiSoundEffects.playEnterGame();
            App.showDashboard();
        });
        AuthAnimations.wireLandingPlayNow(playNow);

        StackPane root = new StackPane(background, playNow);
        root.getStyleClass().add("post-login-landing");
        root.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        root.setMinSize(0, 0);
        StackPane.setAlignment(background, Pos.CENTER);
        StackPane.setAlignment(playNow, Pos.CENTER);

        Runnable fitArtwork = () -> fitArtworkToArea(root, background, homescreen);
        ChangeListener<Number> dimListener = (obs, prev, next) -> {
            if (prev != null && Math.abs(prev.doubleValue() - next.doubleValue()) < SIZE_EPSILON) {
                return;
            }
            fitArtwork.run();
        };

        root.sceneProperty().addListener((obs, was, scene) -> {
            if (scene == null) {
                return;
            }
            scene.widthProperty().addListener(dimListener);
            scene.heightProperty().addListener(dimListener);
            Platform.runLater(fitArtwork);
        });

        root.widthProperty().addListener(dimListener);
        root.heightProperty().addListener(dimListener);

        if (homescreen.getWidth() > 0) {
            Platform.runLater(fitArtwork);
        } else {
            homescreen.widthProperty().addListener((obs, prev, next) -> Platform.runLater(fitArtwork));
            homescreen.heightProperty().addListener((obs, prev, next) -> Platform.runLater(fitArtwork));
        }

        return root;
    }

    /**
     * Scale artwork to fit the visible area without stretching. Uses the full scene
     * size when available so sizing matches the window, not an intermediate layout pass.
     */
    private static void fitArtworkToArea(StackPane root, ImageView view, Image image) {
        double w = resolveAreaWidth(root);
        double h = resolveAreaHeight(root);
        if (w <= 1 || h <= 1 || image.getWidth() <= 0 || image.getHeight() <= 0) {
            return;
        }

        double imageW = image.getWidth();
        double imageH = image.getHeight();
        double scale = Math.min(w / imageW, h / imageH);

        double fitW = imageW * scale;
        view.setFitWidth(fitW);
        view.setFitHeight(0);
    }

    private static double resolveAreaWidth(StackPane root) {
        Scene scene = root.getScene();
        if (scene != null && scene.getWidth() > 1) {
            return scene.getWidth();
        }
        return root.getWidth();
    }

    private static double resolveAreaHeight(StackPane root) {
        Scene scene = root.getScene();
        if (scene != null && scene.getHeight() > 1) {
            return scene.getHeight();
        }
        return root.getHeight();
    }

    private static Image loadHomescreenImage() {
        var url = PostLoginLandingPage.class.getResource("/com/afterclass/images/HOMESCREEN.png");
        if (url == null) {
            url = PostLoginLandingPage.class.getResource("/com/afterclass/images/HOMESCREEEN.png");
        }
        if (url == null) {
            throw new IllegalStateException("HOMESCREEN.png not found");
        }
        return new Image(url.toExternalForm(), 0, 0, true, true, true);
    }
}