package com.afterclass.components;

import com.afterclass.pages.CharacterCustomizerPage;
import com.afterclass.pages.GameHistoryPage;
import com.afterclass.pages.ShopPage;

import javafx.scene.Parent;

/** Reuses built hub screens so HUD navigation does not rebuild heavy UIs every time. */
public final class HubScreenCache {

    private HubScreenCache() {
    }

    public static Parent shop() {
        return ShopPage.getOrCreate();
    }

    public static Parent customizer() {
        return CharacterCustomizerPage.getOrCreate();
    }

    public static Parent history() {
        return GameHistoryPage.getOrCreate();
    }

    public static void clear() {
        ShopPage.clearCache();
        CharacterCustomizerPage.clearCache();
        GameHistoryPage.clearCache();
    }
}