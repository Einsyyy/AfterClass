package com.afterclass.components;

import com.afterclass.pages.AuthAnimations;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;

/** Post-login burgundy header: brand returns to landing. */
public class PostLoginNavBar extends BorderPane {

    public PostLoginNavBar(Runnable onBrand) {
        getStyleClass().add("auth-header-bar");

        Button brand = new Button("AfterClass");
        brand.getStyleClass().add("auth-header-brand");
        brand.setOnAction(e -> {
            if (onBrand != null) {
                onBrand.run();
            }
        });
        AuthAnimations.wireHeaderBrand(brand);

        setLeft(brand);
        BorderPane.setAlignment(brand, Pos.CENTER_LEFT);
        setPadding(new Insets(6, 18, 6, 16));
    }
}