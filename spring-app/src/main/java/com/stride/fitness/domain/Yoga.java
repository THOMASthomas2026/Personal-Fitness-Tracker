package com.stride.fitness.domain;

public class Yoga extends Flexibility {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] { Muscle.Triceps, Muscle.Biceps };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        return calculateCalories(intensity, weight, duration);
    }

    private double calculateCalories(Intensity intensity, double weight, int duration) {
        double met = intensity == Intensity.HIGH ? 4.0 :
                     intensity == Intensity.MEDIUM ? 3.0 : 2.0;
        return met * weight * duration / 60.0;
    }

    @Override
    public String description() {
        return "Yoga";
    }
}
