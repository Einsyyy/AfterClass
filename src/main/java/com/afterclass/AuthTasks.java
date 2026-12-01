package com.afterclass;

import javafx.application.Platform;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** Runs backend auth work off the JavaFX thread and posts results back on it. */
public final class AuthTasks {

    private AuthTasks() {
    }

    public static void run(
            String pendingMessage,
            Labeled messageLabel,
            Runnable setBusy,
            Runnable setIdle,
            Supplier<String> action,
            Consumer<String> onResult
    ) {
        if (messageLabel != null && pendingMessage != null) {
            messageLabel.setText(pendingMessage);
            messageLabel.setStyle("-fx-text-fill: #F0DADA;");
        }
        if (setBusy != null) {
            setBusy.run();
        }
        Thread worker = new Thread(() -> {
            String result = action.get();
            Platform.runLater(() -> {
                if (setIdle != null) {
                    setIdle.run();
                }
                onResult.accept(result);
            });
        }, "afterclass-auth");
        worker.setDaemon(true);
        worker.start();
    }

    public static void setEnabled(boolean enabled, Button... buttons) {
        for (Button button : buttons) {
            if (button != null) {
                button.setDisable(!enabled);
            }
        }
    }

    public static boolean isLoginSuccess(String message) {
        return message != null
                && (message.startsWith("Logged in") || message.startsWith("Account created"));
    }

    public static boolean isPasswordUpdated(String message) {
        return message != null && message.startsWith("Password updated");
    }

    public static boolean isCodeSent(String message) {
        return message != null && message.startsWith("Code sent");
    }
}
