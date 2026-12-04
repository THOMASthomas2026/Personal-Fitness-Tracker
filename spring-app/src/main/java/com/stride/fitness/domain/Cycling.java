package com.stride.fitness.domain;

public class Cycling extends Aerobic {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] {
            Muscle.Glutes, Muscle.Cardio, Muscle.Legs
        };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        return calculateCalories(intensity, weight, duration, 14.0, 8.5, 4.0);
    }

    @Override
    public String description() {
        return "Cycling";
    }
}