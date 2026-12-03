package com.examease.entity;

/** How important a subject is for the student's result. */
public enum Importance {
    HIGH(1.50),
    MEDIUM(1.00),
    LOW(0.70);

    private final double weight;

    Importance(double weight) {
        this.weight = weight;
    }

    public double getWeight() {
        return weight;
    }
}
