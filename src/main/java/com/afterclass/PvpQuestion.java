package com.afterclass;

import java.util.ArrayList;
import java.util.List;

/** PVP question. Images are optional data URLs so they sync across devices. */
public record PvpQuestion(
        String question,
        String questionImage,
        List<String> choices,
        List<String> choiceImages,
        int answer) {

    public PvpQuestion {
        question = question == null ? "" : question.trim();
        questionImage = questionImage == null ? "" : questionImage;
        List<String> cleanedChoices = new ArrayList<>();
        List<String> cleanedImages = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String choice = choices != null && i < choices.size() ? choices.get(i) : "";
            cleanedChoices.add(choice == null ? "" : choice.trim());
            String image = choiceImages != null && i < choiceImages.size() ? choiceImages.get(i) : "";
            cleanedImages.add(image == null ? "" : image);
        }
        choices = List.copyOf(cleanedChoices);
        choiceImages = List.copyOf(cleanedImages);
        answer = Math.max(0, Math.min(3, answer));
    }

    /** Compatibility constructor for older text-only questions. */
    public PvpQuestion(String question, List<String> choices, int answer) {
        this(question, "", choices, List.of("", "", "", ""), answer);
    }

    public boolean isCorrect(int choiceIndex) {
        return choiceIndex == answer;
    }

    public String getCorrectChoice() {
        String text = choices.get(answer);
        if (!text.isBlank()) {
            return text;
        }
        return PvpMedia.hasImage(choiceImages.get(answer)) ? "[image]" : "";
    }

    public String choiceImage(int index) {
        return choiceImages.get(index);
    }

    public String summary() {
        String text = question.isBlank() ? "[image question]" : question;
        return text + "  →  " + getCorrectChoice();
    }
}
