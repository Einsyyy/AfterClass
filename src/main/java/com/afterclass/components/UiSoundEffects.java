package com.afterclass.components;

/** Delegates UI sounds to {@link AudioManager}. */
public final class UiSoundEffects {

    private UiSoundEffects() {
    }

    public static void playEnterGame() {
        AudioManager manager = AudioManager.shared();
        if (manager != null) {
            manager.playLoginSuccess();
        }
    }
}