package com.examease.entity;

/** How hard the subject feels to the student. */
public enum Difficulty {
    EASY(0.90),
    MODERATE(1.10),
    DIFFICULT(1.40);

    private final double weight;

    Difficulty(double weight) {
        this.weight = weight;
    }

    public double getWeight() {
        return weight;
    }
}
