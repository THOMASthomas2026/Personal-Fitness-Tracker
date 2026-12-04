package com.stride.fitness.domain;

public abstract class Aerobic implements Fitness {

    /**
     * Calculates calories burned using an exercise MET value.
     * @param intensity exercise intensity
     * @param weight person's weight in kilograms
     * @param duration duration in minutes
     * @param high MET value at high intensity
     * @param medium MET value at medium intensity
     * @param low MET value at low intensity
     * @return calories burned
     */
    protected double calculateCalories(Intensity intensity, double weight,
                                       int duration, double high,
                                       double medium, double low) {
        double met;

        if (intensity == Intensity.HIGH) {
            met = high;
        } else if (intensity == Intensity.MEDIUM) {
            met = medium;
        } else {
            met = low;
        }

        return met * weight * duration / 60.0;
    }

    @Override
    public String description() {
        return "Aerobic means \"with oxygen.\"";
    }
}