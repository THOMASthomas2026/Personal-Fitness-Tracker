package com.stride.fitness.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "fitness_workout")
public class WorkoutEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private FitnessAccountEntity account;
    private LocalDate workoutDate;
    @Column(name = "plan_day", length = 12)
    private String planDay;
    @Column(name = "exercise_id", nullable = false, length = 64)
    private String exerciseId;
    @Column(nullable = false, length = 10)
    private String intensity;
    @Column(nullable = false)
    private int duration;

    protected WorkoutEntity() {
    }

    public WorkoutEntity(FitnessAccountEntity account, LocalDate workoutDate, String planDay,
                         String exerciseId, String intensity, int duration) {
        this.account = account;
        this.workoutDate = workoutDate;
        this.planDay = planDay;
        this.exerciseId = exerciseId;
        this.intensity = intensity;
        this.duration = duration;
    }

    public Long getId() { return id; }
    public FitnessAccountEntity getAccount() { return account; }
    public LocalDate getWorkoutDate() { return workoutDate; }
    public String getPlanDay() { return planDay; }
    public String getExerciseId() { return exerciseId; }
    public String getIntensity() { return intensity; }
    public int getDuration() { return duration; }
}
