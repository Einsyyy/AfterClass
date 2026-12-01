package com.afterclass.pages;

import com.afterclass.AuthTasks;
import com.afterclass.SessionPrefs;
import com.afterclass.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Ellipse;
import javafx.scene.shape.Line;
import javafx.scene.shape.StrokeLineCap;
public class LoginPage {

    private final Image logoImage;
    private final Runnable onSignUp;
    private final Runnable onForgotPassword;
    private final Runnable onSuccess;

    public LoginPage(
            Image logoImage,
            Runnable onSignUp,
            Runnable onForgotPassword,
            Runnable onSuccess
    ) {
        this.logoImage = logoImage;
        this.onSignUp = onSignUp;
        this.onForgotPassword = onForgotPassword;
        this.onSuccess = onSuccess;
    }

    public Parent getView() {

        ImageView logo = AuthFrame.logo(logoImage);

        Label title = new Label("WELCOME BACK");
        title.getStyleClass().add("auth-title");

        Label subtitle = new Label("Your next adventure starts here.");
        subtitle.getStyleClass().add("auth-sub");

        VBox heading = new VBox(title, subtitle);
        heading.getStyleClass().add("auth-heading");
        heading.setAlignment(Pos.CENTER);

        Label usernameLabel = createLabel("USERNAME");
        TextField usernameField = new TextField();
        usernameField.setPromptText("Enter your username");
        styleTextField(usernameField);
        if (SessionPrefs.rememberEnabled()) {
            usernameField.setText(SessionPrefs.savedUsername());
        }

        Label passwordLabel = createLabel("PASSWORD");
        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Enter your password");
        styleTextField(passwordField);
        passwordField.getStyleClass().add("field-with-eye");

        TextField visiblePassword = new TextField();
        visiblePassword.setPromptText("Enter your password");
        styleTextField(visiblePassword);
        visiblePassword.getStyleClass().add("field-with-eye");
        visiblePassword.setVisible(false);
        visiblePassword.setManaged(false);
        visiblePassword.setMouseTransparent(true);
        visiblePassword.textProperty().bindBidirectional(passwordField.textProperty());

        Button eyeButton = new Button();
        eyeButton.getStyleClass().add("password-eye");
        eyeButton.setFocusTraversable(false);
        Tooltip eyeTip = new Tooltip("Show password");
        eyeButton.setTooltip(eyeTip);
        eyeButton.setGraphic(eyeIcon(false));

        eyeButton.setOnAction(event -> {
            boolean show = !visiblePassword.isVisible();
            visiblePassword.setVisible(show);
            visiblePassword.setManaged(show);
            visiblePassword.setMouseTransparent(!show);
            passwordField.setVisible(!show);
            passwordField.setManaged(!show);
            passwordField.setMouseTransparent(show);
            eyeButton.setGraphic(eyeIcon(show));
            eyeTip.setText(show ? "Hide password" : "Show password");
            TextField active = show ? visiblePassword : passwordField;
            active.requestFocus();
            active.positionCaret(active.getText().length());
        });

        StackPane passwordStack = new StackPane(passwordField, visiblePassword, eyeButton);
        StackPane.setAlignment(eyeButton, Pos.CENTER_RIGHT);
        StackPane.setMargin(eyeButton, new Insets(0, 4, 0, 0));

        CheckBox rememberMe = new CheckBox("Keep me signed in");
        styleCheck(rememberMe);
        rememberMe.setSelected(SessionPrefs.rememberEnabled());

        Button forgotButton = new Button("Forgot password?");
        styleTextLink(forgotButton);
        forgotButton.setOnAction(event -> onForgotPassword.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox options = new HBox(8, rememberMe, spacer, forgotButton);
        options.setAlignment(Pos.CENTER_LEFT);

        Label messageLabel = new Label();
        messageLabel.setWrapText(true);
        messageLabel.setMaxWidth(340);
        messageLabel.getStyleClass().add("auth-message");

        Button loginButton = new Button("LOGIN");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        stylePrimaryButton(loginButton);

        loginButton.setOnAction(event -> {
            String username = usernameField.getText();
            String password = passwordField.getText();
            boolean remember = rememberMe.isSelected();
            AuthTasks.run(
                    "Checking account...",
                    messageLabel,
                    () -> AuthTasks.setEnabled(false, loginButton),
                    () -> AuthTasks.setEnabled(true, loginButton),
                    () -> User.login(username, password),
                    result -> {
                        showMessage(messageLabel, result, AuthTasks.isLoginSuccess(result));
                        if (AuthTasks.isLoginSuccess(result)) {
                            SessionPrefs.saveLogin(username, remember);
                            passwordField.clear();
                            onSuccess.run();
                        }
                    }
            );
        });

        Label accountPrompt = new Label("New to AfterClass?");
        accountPrompt.getStyleClass().add("auth-footnote");

        Button signUpButton = new Button("Create an account");
        styleTextLink(signUpButton);
        signUpButton.setOnAction(event -> onSignUp.run());

        AuthAnimations.wirePrimaryButton(loginButton);
        AuthAnimations.wireTextLink(forgotButton);
        AuthAnimations.wireTextLink(signUpButton);
        AuthAnimations.wirePasswordEye(eyeButton);
        AuthAnimations.wireAuthFields(usernameField, passwordField, visiblePassword);

        HBox signUpContainer = new HBox(5, accountPrompt, signUpButton);
        signUpContainer.setAlignment(Pos.CENTER);

        VBox form = new VBox();
        form.getStyleClass().add("auth-form");
        form.setAlignment(Pos.CENTER_LEFT);
        form.getChildren().addAll(
                usernameLabel,
                usernameField,
                passwordLabel,
                passwordStack,
                options,
                messageLabel
        );

        VBox loginPanel = new VBox();
        loginPanel.setAlignment(Pos.CENTER);
        loginPanel.setPrefWidth(420);
        loginPanel.setMaxWidth(460);
        loginPanel.getStyleClass().addAll("auth-card", "auth-card-panel");
        loginPanel.setPadding(new Insets(18, 24, 26, 24));
        loginPanel.getChildren().addAll(
                heading,
                form,
                loginButton,
                signUpContainer
        );
        return AuthFrame.columns(logo, loginPanel, 528.0);
    }

    private static Node eyeIcon(boolean passwordVisible) {
        Color color = Color.web("#751C2B");
        Ellipse outline = new Ellipse(9, 6.5, 8.2, 4.6);
        outline.setFill(Color.TRANSPARENT);
        outline.setStroke(color);
        outline.setStrokeWidth(1.45);
        Circle pupil = new Circle(9, 6.5, 2.15);
        pupil.setFill(color);
        Group icon = new Group(outline, pupil);
        if (passwordVisible) {
            Line slash = new Line(2.2, 11.4, 15.8, 1.6);
            slash.setStroke(color);
            slash.setStrokeWidth(1.55);
            slash.setStrokeLineCap(StrokeLineCap.ROUND);
            icon.getChildren().add(slash);
        }
        icon.setMouseTransparent(true);
        return icon;
    }

    private static void styleCheck(CheckBox box) {
        box.getStyleClass().add("check");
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

    private void styleTextLink(Button button) {
        button.getStyleClass().addAll("btn-quiet-on-dark", "auth-text-link");
    }

    private void showMessage(Label label, String message, boolean success) {
        label.setText(message);
        label.getStyleClass().removeAll("auth-message-ok", "auth-message-bad");
        label.getStyleClass().add(success ? "auth-message-ok" : "auth-message-bad");
        AuthAnimations.revealMessage(label, success);
    }
}
