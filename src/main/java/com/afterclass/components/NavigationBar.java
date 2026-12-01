package com.afterclass.components;

import com.afterclass.pages.AuthAnimations;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;

/** Full-width burgundy auth header: brand left, LOGIN / SIGN UP pills right. */
public class NavigationBar extends BorderPane {

    private final Button loginButton;
    private final Button signUpButton;

    public NavigationBar(Runnable onHome, Runnable onLogin, Runnable onSignUp) {
        getStyleClass().add("auth-header-bar");

        Button brand = new Button("AfterClass");
        brand.getStyleClass().add("auth-header-brand");
        brand.setOnAction(e -> {
            if (onHome != null) {
                onHome.run();
            }
        });
        AuthAnimations.wireHeaderBrand(brand);

        loginButton = navButton("LOGIN", onLogin);
        signUpButton = navButton("SIGN UP", onSignUp);
        AuthAnimations.addPillHover(loginButton);
        AuthAnimations.addPillHover(signUpButton);

        HBox actions = new HBox(10, loginButton, signUpButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        setLeft(brand);
        setRight(actions);
        BorderPane.setAlignment(brand, Pos.CENTER_LEFT);
        BorderPane.setAlignment(actions, Pos.CENTER_RIGHT);
        setPadding(new Insets(6, 18, 6, 16));
    }

    public void setActive(String page) {
        setActive(page, true);
    }

  /** @param lockActiveTab false on Forgot Password so LOGIN remains clickable. */
    public void setActive(String page, boolean lockActiveTab) {
        boolean login = "login".equals(page);
        boolean signUp = "signup".equals(page);
        applyState(loginButton, login);
        applyState(signUpButton, signUp);
        loginButton.setDisable(lockActiveTab && login);
        signUpButton.setDisable(lockActiveTab && signUp);
    }

    private static Button navButton(String label, Runnable action) {
        Button button = new Button(label);
        button.getStyleClass().add("auth-nav-btn");
        button.setOnAction(e -> action.run());
        return button;
    }

    private static void applyState(Button button, boolean active) {
        button.getStyleClass().removeAll(
                "auth-nav-btn-header-active",
                "auth-nav-btn-header-inactive");
        button.getStyleClass().add(active
                ? "auth-nav-btn-header-active"
                : "auth-nav-btn-header-inactive");
    }
}