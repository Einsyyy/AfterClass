package com.afterclass.pages;

import com.afterclass.AuthTasks;
import com.afterclass.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;

public class ForgotPasswordPage {

    private final Image logoImage;
    private final Runnable onLogin;

    public ForgotPasswordPage(Image logoImage, Runnable onLogin) {
        this.logoImage = logoImage;
        this.onLogin = onLogin;
    }

    public Parent getView() {

        ImageView logo = AuthFrame.logo(logoImage);

        Label title = new Label("RESET PASSWORD");
        title.getStyleClass().add("auth-title");

        Label subtitle = new Label("Don't worry. We'll help you get back in.");
        subtitle.getStyleClass().add("auth-sub");
        subtitle.setWrapText(true);

        VBox heading = new VBox(title, subtitle);
        heading.getStyleClass().add("auth-heading");
        heading.setAlignment(Pos.CENTER);

        Label description = new Label(
                "Enter your email, send a code, then choose a new password."
        );
        description.getStyleClass().add("auth-sub");
        description.setWrapText(true);
        description.setMaxWidth(380);

        Label emailLabel = createLabel("EMAIL ADDRESS");
        TextField emailField = new TextField();
        emailField.setPromptText("Enter your registered email");
        styleTextField(emailField);

        Button sendCodeButton = new Button("SEND CODE");
        styleSecondaryButton(sendCodeButton);

        Label codeLabel = createLabel("VERIFICATION CODE");
        TextField codeField = new TextField();
        codeField.setPromptText("6-digit code from email");
        styleTextField(codeField);

        Label passwordLabel = createLabel("NEW PASSWORD");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter a new password");
        styleTextField(passwordField);

        Label confirmLabel = createLabel("CONFIRM PASSWORD");
        PasswordField confirmField = new PasswordField();
        confirmField.setPromptText("Re-enter new password");
        styleTextField(confirmField);

        Label message = new Label();
        message.setWrapText(true);
        message.setMaxWidth(380);
        message.getStyleClass().add("auth-message");

        Button resetButton = new Button("CHANGE PASSWORD");
        stylePrimaryButton(resetButton);

        sendCodeButton.setOnAction(event -> {
            String email = emailField.getText();
            AuthTasks.run(
                    "Sending code...",
                    message,
                    () -> AuthTasks.setEnabled(false, sendCodeButton, resetButton),
                    () -> AuthTasks.setEnabled(true, sendCodeButton, resetButton),
                    () -> User.requestPasswordReset(email),
                    result -> showMessage(message, result, AuthTasks.isCodeSent(result))
            );
        });

        AuthAnimations.wirePrimaryButton(resetButton);
        AuthAnimations.wireSecondaryButton(sendCodeButton);
        AuthAnimations.wireAuthFields(
                emailField, codeField, passwordField, confirmField);

        resetButton.setOnAction(event -> {
            String email = emailField.getText();
            String code = codeField.getText();
            String password = passwordField.getText();
            String confirm = confirmField.getText();
            AuthTasks.run(
                    "Updating password...",
                    message,
                    () -> AuthTasks.setEnabled(false, sendCodeButton, resetButton),
                    () -> AuthTasks.setEnabled(true, sendCodeButton, resetButton),
                    () -> User.resetPassword(email, code, password, confirm),
                    result -> {
                        showMessage(message, result, AuthTasks.isPasswordUpdated(result));
                        if (AuthTasks.isPasswordUpdated(result)) {
                            passwordField.clear();
                            confirmField.clear();
                            onLogin.run();
                        }
                    }
            );
        });

        VBox form = new VBox();
        form.getStyleClass().add("auth-form");
        form.setAlignment(Pos.CENTER_LEFT);
        form.getChildren().addAll(
                emailLabel,
                emailField,
                sendCodeButton,
                codeLabel,
                codeField,
                passwordLabel,
                passwordField,
                confirmLabel,
                confirmField
        );

        VBox panel = new VBox();
        panel.setAlignment(Pos.CENTER);
        panel.setPrefWidth(420);
        panel.setMaxWidth(460);
        panel.getStyleClass().addAll("auth-card", "auth-card-panel");
        panel.setPadding(new Insets(18, 24, 26, 24));
        panel.getChildren().addAll(
                heading,
                description,
                form,
                message,
                resetButton
        );
        return AuthFrame.columns(logo, panel, null);
    }

    private Label createLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("auth-label");
        return label;
    }

    private void styleTextField(TextField field) {
        field.getStyleClass().add("field");
        field.setMaxWidth(Double.MAX_VALUE);
    }

    private void stylePrimaryButton(Button button) {
        button.getStyleClass().addAll("btn-primary", "auth-btn-primary");
        button.setMaxWidth(Double.MAX_VALUE);
    }

    private void styleSecondaryButton(Button button) {
        button.getStyleClass().addAll("btn-secondary-on-dark", "auth-btn-secondary");
        button.setMaxWidth(Double.MAX_VALUE);
    }

    private void showMessage(Label label, String message, boolean success) {
        label.setText(message);
        label.getStyleClass().removeAll("auth-message-ok", "auth-message-bad");
        label.getStyleClass().add(success ? "auth-message-ok" : "auth-message-bad");
        AuthAnimations.revealMessage(label, success);
    }
}