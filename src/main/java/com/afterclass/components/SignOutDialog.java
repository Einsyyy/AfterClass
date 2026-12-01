package com.afterclass.components;

import com.afterclass.App;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

/** Sign-out prompt using the whattodo.png artwork — Sign out vs exit the app. */
public final class SignOutDialog {

    private static Image cachedArt;

    private SignOutDialog() {
    }

    public static void show() {
        Image art = sharedArt();
        double displayWidth = 360;
        double displayHeight = displayWidth * art.getHeight() / art.getWidth();

        ImageView view = new ImageView(art);
        view.setFitWidth(displayWidth);
        view.setPreserveRatio(true);
        view.setSmooth(true);

        Button signOut = hotspot("Sign out to the login screen");
        Button exit = hotspot("Exit AfterClass completely");
        double hitW = displayWidth * 0.44;
        double hitH = Math.max(48, displayHeight * 0.26);
        signOut.setPrefSize(hitW, hitH);
        exit.setPrefSize(hitW, hitH);

        HBox hits = new HBox(6, signOut, exit);
        hits.setAlignment(Pos.CENTER);

        StackPane card = new StackPane(view, hits);
        card.getStyleClass().add("sign-out-dialog-card");
        StackPane.setAlignment(hits, Pos.BOTTOM_CENTER);
        StackPane.setMargin(hits, new Insets(0, 0, displayHeight * 0.11, 0));

        Dialog<Void> dialog = new Dialog<>();
        signOut.setOnAction(e -> {
            dialog.close();
            App.completeSignOut();
        });
        exit.setOnAction(e -> {
            dialog.close();
            App.exitApplication();
        });
        dialog.setTitle("AfterClass");
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CANCEL);
        dialog.getDialogPane().setContent(card);
        dialog.getDialogPane().getStyleClass().add("sign-out-dialog-pane");
        var css = SignOutDialog.class.getResource("/com/afterclass/afterclass.css");
        if (css != null) {
            dialog.getDialogPane().getStylesheets().add(css.toExternalForm());
        }
        dialog.showAndWait();
    }

    private static Button hotspot(String tooltip) {
        Button button = new Button();
        button.getStyleClass().add("sign-out-hotspot");
        button.setFocusTraversable(false);
        Tooltip.install(button, new Tooltip(tooltip));
        return button;
    }

    private static Image sharedArt() {
        if (cachedArt != null) {
            return cachedArt;
        }
        var url = SignOutDialog.class.getResource("/com/afterclass/images/whattodo.png");
        if (url == null) {
            throw new IllegalStateException("whattodo.png not found");
        }
        cachedArt = new Image(url.toExternalForm(), 0, 0, true, true, true);
        return cachedArt;
    }
}