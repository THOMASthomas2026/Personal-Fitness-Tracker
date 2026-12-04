package com.stride.fitness.domain;

public class Plyometrics extends Anaerobic {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] {
            Muscle.Abs, Muscle.Legs, Muscle.Glutes
        };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        return calculateCalories(intensity, weight, duration, 7.4, 4.8, 2.5);
    }

    @Override
    public String description() {
        return "Plyometrics";
    }
}