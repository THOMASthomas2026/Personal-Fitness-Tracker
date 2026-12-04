package com.stride.fitness.domain;

public abstract class Anaerobic implements Fitness {

    /**
     * Calculates calories burned using the exercise MET value.
     * @param intensity exercise intensity
     * @param weight person's weight in kilograms
     * @param duration duration in minutes
     * @param high high-intensity MET value
     * @param medium medium-intensity MET value
     * @param low low-intensity MET value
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
        return "Anaerobic means \"without oxygen.\"";
    }
}