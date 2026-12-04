package com.stride.fitness.domain;

import java.util.ArrayList;
import java.util.List;

public class DailyExercise {

    private Fitness[] exerciseList;
    private int duration;
    private double calorieTarget;
    private Profile profile;

    public DailyExercise(Fitness[] exerciseList, int duration,
                         double calorieTarget, Profile profile) {
        this.exerciseList = exerciseList == null ? new Fitness[0] : exerciseList.clone();
        this.duration = duration;
        this.calorieTarget = calorieTarget;
        this.profile = profile;
    }

    public DailyExercise(Fitness[] exerciseList, Profile profile) {
        this(exerciseList, 60, 500.0, profile);
    }

    public int getSize() {
        return exerciseList.length;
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

    public void setDuration(int duration) {
        this.duration = duration;
    }

    public void setCalorieTarget(double target) {
        this.calorieTarget = target;
    }

    public void setProfile(Profile profile) {
        this.profile = profile;
    }

    public Fitness[] getExerciseList() {
        return exerciseList.clone();
    }

    public int getDuration() {
        return duration;
    }

    public double getCalorieTarget() {
        return calorieTarget;
    }

    public Profile getProfile() {
        return profile;
    }

    /**
     * Returns exercises that target every requested muscle.
     * @param targetMuscle requested muscle groups
     * @return matching exercises, or null if none match
     */
    public Fitness[] getExercises(Muscle[] targetMuscle) {
        if (targetMuscle == null || targetMuscle.length == 0) {
            return null;
        }

        List<Fitness> matches = new ArrayList<Fitness>();

        for (Fitness exercise : exerciseList) {
            if (exercise == null) {
                continue;
            }

            Muscle[] affected = exercise.muscleTargeted();
            if (affected == null) {
                continue;
            }

            boolean allFound = true;

            for (Muscle target : targetMuscle) {
                boolean found = false;

                for (Muscle muscle : affected) {
                    if (muscle == target) {
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    allFound = false;
                    break;
                }
            }

            if (allFound) {
                matches.add(exercise);
            }
        }

        return matches.isEmpty() ? null : matches.toArray(new Fitness[0]);
    }

    /**
     * Returns exercises that target at least one requested muscle.
     * @param targetMuscle requested muscle groups
     * @return matching exercises, or null if none match
     */
    public Fitness[] getAllExercises(Muscle[] targetMuscle) {
        if (targetMuscle == null || targetMuscle.length == 0) {
            return null;
        }

        List<Fitness> matches = new ArrayList<Fitness>();

        for (Fitness exercise : exerciseList) {
            if (exercise == null) {
                continue;
            }

            Muscle[] affected = exercise.muscleTargeted();
            if (affected == null) {
                continue;
            }

            boolean found = false;

            for (Muscle target : targetMuscle) {
                for (Muscle muscle : affected) {
                    if (muscle == target) {
                        found = true;
                        break;
                    }
                }

                if (found) {
                    break;
                }
            }

            if (found) {
                matches.add(exercise);
            }
        }

        return matches.isEmpty() ? null : matches.toArray(new Fitness[0]);
    }
}