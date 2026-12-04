package com.stride.fitness.domain;

public class Squat extends Endurance {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] { Muscle.Glutes, Muscle.Abs, Muscle.Back };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        double met = intensity == Intensity.HIGH ? 7.0 :
                     intensity == Intensity.MEDIUM ? 5.0 : 2.5;
        return met * weight * duration / 60.0;
    }

    @Override
    public String description() {
        return "Squat";
    }
}