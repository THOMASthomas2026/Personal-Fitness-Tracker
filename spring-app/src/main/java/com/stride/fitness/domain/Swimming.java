package com.stride.fitness.domain;

public class Swimming extends Aerobic {

    private SwimmingType swimmingType;

    public Swimming(SwimmingType type) {
        this.swimmingType = type;
    }

    public Swimming() {
        this(SwimmingType.Freestyle);
    }

    public void setSwimmingType(SwimmingType type) {
        this.swimmingType = type;
    }

    public SwimmingType getSwimmingType() {
        return swimmingType;
    }

    @Override
    public Muscle[] muscleTargeted() {
        if (swimmingType == SwimmingType.ButterflyStroke) {
            return new Muscle[] {
                Muscle.Abs, Muscle.Back, Muscle.Shoulders,
                Muscle.Biceps, Muscle.Triceps
            };
        }

        if (swimmingType == SwimmingType.Breaststroke) {
            return new Muscle[] { Muscle.Glutes, Muscle.Cardio };
        }

        return new Muscle[] { Muscle.Arms, Muscle.Legs, Muscle.Cardio };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        return calculateCalories(intensity, weight, duration, 10.0, 8.3, 6.0);
    }

    @Override
    public String description() {
        return "Swimming";
    }
}