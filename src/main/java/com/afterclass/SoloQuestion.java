package com.afterclass;

import java.util.ArrayList;
import java.util.List;

public final class SoloQuestion {

    private final String question;
    private final String questionImage;
    private final List<String> choices;
    private final List<String> choiceImages;
    private final int answer;

    public SoloQuestion(
            String question,
            String questionImage,
            List<String> choices,
            List<String> choiceImages,
            int answer) {
        this.question = question == null ? "" : question;
        this.questionImage = questionImage == null ? "" : questionImage;
        this.choices = List.copyOf(choices);
        List<String> images = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            String image = choiceImages != null && i < choiceImages.size() ? choiceImages.get(i) : "";
            images.add(image == null ? "" : image);
        }
        this.choiceImages = List.copyOf(images);
        this.answer = answer;
    }

    public String getQuestion() {
        return question;
    }

    public String getQuestionImage() {
        return questionImage;
    }

    public List<String> getChoices() {
        return choices;
    }

    public List<String> getChoiceImages() {
        return choiceImages;
    }

    public String getChoiceImage(int index) {
        return choiceImages.get(index);
    }

    public int getAnswer() {
        return answer;
    }

    public String getCorrectChoice() {
        String text = choices.get(answer);
        if (!text.isBlank()) {
            return text;
        }
        return SoloMedia.shortName(choiceImages.get(answer));
    }

    public boolean isCorrect(int choiceIndex) {
        return choiceIndex == answer;
    }

    public boolean hasQuestionImage() {
        return SoloMedia.hasImage(questionImage);
    }

    public boolean choiceHasImage(int index) {
        return SoloMedia.hasImage(choiceImages.get(index));
    }

    public String summary() {
        String text = question.isBlank() ? "[image question]" : question;
        return text + "  →  " + getCorrectChoice();
    }
}
