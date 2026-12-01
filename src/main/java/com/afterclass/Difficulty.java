package com.afterclass;

public enum Difficulty {
    EASY("easy", "Easy"),
    MODERATE("moderate", "Moderate"),
    DIFFICULT("difficult", "Difficult");

    private final String folderName;
    private final String label;

    Difficulty(String folderName, String label) {
        this.folderName = folderName;
        this.label = label;
    }

    public String getFolderName() {
        return folderName;
    }

    public String getLabel() {
        return label;
    }
}
