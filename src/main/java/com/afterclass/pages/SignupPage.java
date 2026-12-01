package com.afterclass.pages;

import com.afterclass.AuthTasks;
import com.afterclass.EmailVerification;
import com.afterclass.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

public class SignupPage {

    private final Image logoImage;
    private final Runnable onLogin;
    private final Runnable onSuccess;

    public SignupPage(Image logoImage, Runnable onLogin, Runnable onSuccess) {
        this.logoImage = logoImage;
        this.onLogin = onLogin;
        this.onSuccess = onSuccess;
    }

    public Parent getView() {
        ImageView logo = AuthFrame.logo(logoImage);

        Label title = new Label("JOIN AFTERCLASS");
        title.getStyleClass().add("auth-title");
        title.setMaxWidth(Double.MAX_VALUE);
        title.setAlignment(Pos.CENTER);
        Label subtitle = new Label("Create your account and begin your journey.");
        subtitle.getStyleClass().addAll("auth-sub", "auth-sub-centered");
        subtitle.setWrapText(true);
        subtitle.setMaxWidth(Double.MAX_VALUE);
        subtitle.setAlignment(Pos.CENTER);
        VBox heading = new VBox(title, subtitle);
        heading.getStyleClass().add("auth-heading");
        heading.setAlignment(Pos.CENTER);

        TextField usernameField = field("Choose a username");
        TextField emailField = field("Enter your email address");
        TextField codeField = field("6-digit code from email");

        Button sendCodeButton = new Button("SEND CODE");
        sendCodeButton.getStyleClass().addAll("btn-secondary-on-dark", "auth-btn-secondary");
        HBox codeRow = new HBox(codeField, sendCodeButton);
        codeRow.getStyleClass().add("auth-code-row");
        HBox.setHgrow(codeField, Priority.ALWAYS);
        HBox.setHgrow(sendCodeButton, Priority.NEVER);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Create a password");
        styleField(passwordField);
        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Re-enter your password");
        styleField(confirmPasswordField);

        Label messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(380);
        messageLabel.getStyleClass().add("auth-message");
        messageLabel.setMinHeight(0);
        messageLabel.setPrefHeight(0);
        messageLabel.setManaged(false);
        messageLabel.setVisible(false);

        Button createAccountButton = new Button("CREATE ACCOUNT");
        createAccountButton.getStyleClass().addAll("btn-primary", "auth-btn-primary");
        createAccountButton.setMaxWidth(Double.MAX_VALUE);

        sendCodeButton.setOnAction(event -> {
            String email = emailField.getText();
            AuthTasks.run(
                    "Sending code...",
                    messageLabel,
                    () -> AuthTasks.setEnabled(false, sendCodeButton, createAccountButton),
                    () -> AuthTasks.setEnabled(true, sendCodeButton, createAccountButton),
                    () -> EmailVerification.sendCode(email),
                    result -> showMessage(messageLabel, result, AuthTasks.isCodeSent(result))
            );
        });

        createAccountButton.setOnAction(event -> {
            String username = usernameField.getText().trim();
            String email = emailField.getText().trim();
            String code = codeField.getText().trim();
            String password = passwordField.getText();
            String confirmPassword = confirmPasswordField.getText();
            if (username.isEmpty() || email.isEmpty() || code.isEmpty()
                    || password.isEmpty() || confirmPassword.isEmpty()) {
                showMessage(messageLabel, "Please complete all fields.", false);
                return;
            }
            if (!password.equals(confirmPassword)) {
                showMessage(messageLabel, "Passwords do not match.", false);
                return;
            }
            AuthTasks.run(
                    "Creating account...",
                    messageLabel,
                    () -> AuthTasks.setEnabled(false, sendCodeButton, createAccountButton),
                    () -> AuthTasks.setEnabled(true, sendCodeButton, createAccountButton),
                    () -> User.register(email, code, username, password, confirmPassword),
                    result -> {
                        showMessage(messageLabel, result, AuthTasks.isLoginSuccess(result));
                        if (AuthTasks.isLoginSuccess(result)) {
                            passwordField.clear();
                            confirmPasswordField.clear();
                            onSuccess.run();
                        }
                    }
            );
        });

        Label accountPrompt = new Label("Already have an account?");
        accountPrompt.getStyleClass().add("auth-footnote");
        Button loginButton = new Button("LOGIN");
        loginButton.getStyleClass().addAll("btn-quiet-on-dark", "auth-text-link");
        loginButton.setOnAction(event -> onLogin.run());

        AuthAnimations.wirePrimaryButton(createAccountButton);
        AuthAnimations.wireSecondaryButton(sendCodeButton);
        AuthAnimations.wireTextLink(loginButton);
        AuthAnimations.wireAuthFields(
                usernameField, emailField, codeField, passwordField, confirmPasswordField);

        HBox loginContainer = new HBox(6, accountPrompt, loginButton);
        loginContainer.setAlignment(Pos.CENTER);

        VBox signupActions = new VBox(messageLabel, createAccountButton, loginContainer);
        signupActions.getStyleClass().add("auth-signup-actions");
        signupActions.setAlignment(Pos.CENTER);
        signupActions.setFillWidth(true);
        signupActions.setMaxWidth(Double.MAX_VALUE);

        VBox form = new VBox(
                label("USERNAME"), usernameField,
                label("EMAIL ADDRESS"), emailField,
                label("VERIFICATION CODE"), codeRow,
                label("PASSWORD"), passwordField,
                label("CONFIRM PASSWORD"), confirmPasswordField);
        form.getStyleClass().addAll("auth-form", "auth-form-compact");
        form.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(heading, form, signupActions);
        panel.setAlignment(Pos.CENTER);
        panel.getStyleClass().addAll(
                "auth-card", "auth-card-panel", "auth-card-panel-compact", "auth-card-signup-fit");
        panel.setPadding(new Insets(14, 24, 20, 24));
        return AuthFrame.columns(logo, panel, null);
    }

    private static Label label(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("auth-label");
        return label;
    }

    private static TextField field(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        styleField(field);
        return field;
    }

    private static void styleField(TextField field) {
        field.getStyleClass().add("field");
        field.setMaxWidth(Double.MAX_VALUE);
    }

    private static void showMessage(Label label, String message, boolean success) {
        label.setText(message);
        label.getStyleClass().removeAll("auth-message-ok", "auth-message-bad");
        label.getStyleClass().add(success ? "auth-message-ok" : "auth-message-bad");
        label.setManaged(true);
        label.setVisible(true);
        label.setPrefHeight(javafx.scene.layout.Region.USE_COMPUTED_SIZE);
        AuthAnimations.revealMessage(label, success);
    }
}
