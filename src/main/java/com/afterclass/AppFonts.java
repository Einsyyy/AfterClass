package com.afterclass;

import javafx.scene.text.Font;

/** Loads bundled UI fonts before the first scene is shown. */
public final class AppFonts {

    private static boolean loaded;

    private AppFonts() {
    }

    public static void load() {
        if (loaded) {
            return;
        }
        loadResource("/com/afterclass/fonts/Nunito-Regular.ttf");
        loadResource("/com/afterclass/fonts/Nunito-Bold.ttf");
        loadResource("/com/afterclass/fonts/Nunito-ExtraBold.ttf");
        loaded = true;
    }

    private static void loadResource(String resourcePath) {
        var url = AppFonts.class.getResource(resourcePath);
        if (url == null) {
            return;
        }
        try {
            var bytes = url.openStream().readAllBytes();
            if (bytes.length < 1_000) {
                return;
            }
            Font loaded = Font.loadFont(url.toExternalForm(), 12);
            if (loaded != null) {
                Font.loadFont(url.toExternalForm(), 14);
                Font.loadFont(url.toExternalForm(), 24);
            }
        } catch (Exception ignored) {
            // Fall back to system sans-serif stack from CSS.
        }
    }
}