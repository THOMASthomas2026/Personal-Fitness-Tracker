package com.stride.fitness.domain;

public class TaiChi extends Flexibility {

    @Override
    public Muscle[] muscleTargeted() {
        return new Muscle[] { Muscle.Arms, Muscle.Legs };
    }

    @Override
    public double calorieLoss(Intensity intensity, double weight, int duration) {
        double met = intensity == Intensity.HIGH ? 5.0 :
                     intensity == Intensity.MEDIUM ? 3.0 : 1.5;
        return met * weight * duration / 60.0;
    }

    @Override
    public String description() {
        return "TaiChi";
    }
}