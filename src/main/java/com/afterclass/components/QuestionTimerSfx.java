package com.afterclass.components;

/**
 * Plays timer ticks once per second threshold per question (e.g. 5…1s left).
 * Call {@link #reset()} when a new question starts.
 */
public final class QuestionTimerSfx {

    private int boundQuestion = -1;
    private int lastTickSecond = -1;

    public void onCountdown(int questionIndex, int secondsLeft) {
        if (questionIndex != boundQuestion) {
            boundQuestion = questionIndex;
            lastTickSecond = -1;
        }
        if (secondsLeft < 1 || secondsLeft > 5) {
            return;
        }
        if (secondsLeft == lastTickSecond) {
            return;
        }
        lastTickSecond = secondsLeft;
        AudioManager.shared().playTimerTick();
    }

    public void reset() {
        boundQuestion = -1;
        lastTickSecond = -1;
    }
}