package com.stride.fitness.domain;

public class WeightLifting extends Anaerobic {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] {
            Muscle.Shoulders, Muscle.Legs, Muscle.Arms, Muscle.Triceps
        };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        return calculateCalories(intensity, weight, duration, 6.0, 5.0, 3.5);
    }

    @Override
    public String description() {
        return "WeightLifting";
    }
}