package com.stride.fitness.domain;

import java.util.Locale;

public class WeeklyExercise {

    private Fitness[] exerciseList;
    private int days;
    private double weeklyCalorieTarget;
    private Profile profile;

    public WeeklyExercise(Fitness[] exerciseList, int days,
                          double weeklyCalorieTarget, Profile profile) {
        this.exerciseList = exerciseList == null ? new Fitness[0] : exerciseList.clone();
        this.days = days;
        this.weeklyCalorieTarget = weeklyCalorieTarget;
        this.profile = profile;
    }

    public WeeklyExercise(Fitness[] exerciseList, Profile profile) {
        this(exerciseList, 7, 3500.0, profile);
    }

    public void addExercise(Fitness ex) {
        if (ex == null) {
            return;
        }

        Fitness[] updated = new Fitness[exerciseList.length + 1];
        System.arraycopy(exerciseList, 0, updated, 0, exerciseList.length);
        updated[exerciseList.length] = ex;
        exerciseList = updated;
    }

    public void removeExercise(Fitness ex) {
        int index = -1;

        for (int i = 0; i < exerciseList.length; i++) {
            if (exerciseList[i] == ex) {
                index = i;
                break;
            }
        }

        if (index == -1) {
            return;
        }

        Fitness[] updated = new Fitness[exerciseList.length - 1];

        for (int i = 0, j = 0; i < exerciseList.length; i++) {
            if (i != index) {
                updated[j++] = exerciseList[i];
            }
        }

        exerciseList = updated;
    }

    public void setExerciseList(Fitness[] list) {
        exerciseList = list == null ? new Fitness[0] : list.clone();
    }

    public void setDays(int days) {
        this.days = days;
    }

    public void setWeeklyCalorieTarget(double target) {
        weeklyCalorieTarget = target;
    }

    public void setProfile(Profile profile) {
        this.profile = profile;
    }

    public Fitness[] getExerciseList() {
        return exerciseList.clone();
    }

    public int getSize() {
        return exerciseList.length;
    }

    public int getDays() {
        return days;
    }

    public Profile getProfile() {
        return profile;
    }

    public double getWeeklyCalorieTarget() {
        return weeklyCalorieTarget;
    }

    /**
     * Creates one daily plan for each workout day.
     * @param intensity desired workout intensity
     * @return array of daily exercise plans
     */
    public DailyExercise[] getWeeklyExercises(Intensity intensity) {
        if (days <= 0 || exerciseList.length == 0 || exerciseList.length < days) {
            return new DailyExercise[0];
        }

        if (profile == null) {
            return new DailyExercise[0];
        }

        DailyExercise[] plans = new DailyExercise[days];
        double dailyTarget = weeklyCalorieTarget / days;

        for (int i = 0; i < days; i++) {
            Fitness exercise = exerciseList[i];
            if (exercise == null) {
                return new DailyExercise[0];
            }

            double caloriesPerMinute =
                exercise.calorieLoss(intensity, profile.getWeight(), 1);

            int duration = caloriesPerMinute > 0
                ? (int) (dailyTarget / caloriesPerMinute)
                : 0;

            plans[i] = new DailyExercise(
                new Fitness[] { exercise },
                duration,
                dailyTarget,
                profile
            );
        }

        return plans;
    }

    /**
     * Creates daily plans using LOW intensity.
     * @return array of daily exercise plans
     */
    public DailyExercise[] getWeeklyExercises() {
        return getWeeklyExercises(Intensity.LOW);
    }

    /**
     * Calculates the daily calorie reduction needed to reach a target weight.
     * @param targetWeight desired weight in kilograms
     * @param withInDays number of days available
     * @return formatted weight-loss suggestion
     */
    public String targetedCalorieLoss(double targetWeight, int withInDays) {
        if (profile == null) {
            return "Profile is not set";
        }

        if (withInDays <= 0) {
            return "Invalid number of days";
        }

        if (targetWeight > profile.getWeight()) {
            return "Only works to lose weight";
        }

        double weightToLose = profile.getWeight() - targetWeight;
        double totalCalories = weightToLose * 7000.0;
        double dailyCalories = totalCalories / withInDays;
        double currentIntake = profile.dailyCalorieIntake();
        double newIntake = currentIntake - dailyCalories;

        return String.format(Locale.US,
            "You need to lose %.2f calories per day or decrease your intake from %.2f to %.2f in order to lose %.2f kg of weight",
            dailyCalories, currentIntake, newIntake, weightToLose);
    }
}