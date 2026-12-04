package com.stride.fitness.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "fitness_workout")
public class WorkoutEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private LocalDate workoutDate;
    private String planDay;
    private String exerciseId;
    private String intensity;
    private int duration;

    protected WorkoutEntity() {
    }

    public WorkoutEntity(LocalDate workoutDate, String planDay, String exerciseId,
                         String intensity, int duration) {
        this.workoutDate = workoutDate;
        this.planDay = planDay;
        this.exerciseId = exerciseId;
        this.intensity = intensity;
        this.duration = duration;
    }

    public Long getId() { return id; }
    public LocalDate getWorkoutDate() { return workoutDate; }
    public String getPlanDay() { return planDay; }
    public String getExerciseId() { return exerciseId; }
    public String getIntensity() { return intensity; }
    public int getDuration() { return duration; }
}
