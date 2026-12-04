package com.stride.fitness.domain;

public class PullUp extends Endurance {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] { Muscle.Biceps, Muscle.Arms };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        double met = intensity == Intensity.HIGH ? 7.5 :
                     intensity == Intensity.MEDIUM ? 6.0 : 4.8;
        return met * weight * duration / 60.0;
    }

    @Override
    public String description() {
        return "PullUp";
    }
}