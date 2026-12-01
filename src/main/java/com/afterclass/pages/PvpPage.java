package com.afterclass.pages;

import com.afterclass.App;
import com.afterclass.components.ModeScreen;

import javafx.scene.Parent;

public final class PvpPage {

    private PvpPage() {
    }

    public static Parent create() {
        return ModeScreen.pvpHub(
                ModeScreen.pvpLandingCard(
                        "Create Lobby",
                        "Build a custom quiz, set the timer, and invite classmates.",
                        "🎮",
                        App::showPvpHostSetup),
                ModeScreen.pvpLandingCard(
                        "Join Lobby",
                        "Enter a room code and compete for speed-based points.",
                        "🚪",
                        App::showPvpJoin));
    }
}