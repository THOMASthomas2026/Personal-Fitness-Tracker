package com.stride.fitness.persistence;

import com.stride.fitness.domain.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "fitness_profile")
public class ProfileEntity {
    @Id
    private Long id;
    private String name;
    private int age;
    private double height;
    private double weight;
    private double weeklyTarget;
    @Enumerated(EnumType.STRING)
    private Gender gender;
    @Column(name = "sample_profile")
    private boolean sample;

    protected ProfileEntity() {
    }

    public ProfileEntity(Long id, String name, int age, double height, double weight,
                         double weeklyTarget, Gender gender, boolean sample) {
        this.id = id;
        this.name = name;
        this.age = age;
        this.height = height;
        this.weight = weight;
        this.weeklyTarget = weeklyTarget;
        this.gender = gender;
        this.sample = sample;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public double getHeight() { return height; }
    public double getWeight() { return weight; }
    public double getWeeklyTarget() { return weeklyTarget; }
    public Gender getGender() { return gender; }
    public boolean isSample() { return sample; }
    public void setWeeklyTarget(double weeklyTarget) { this.weeklyTarget = weeklyTarget; }

    public void update(String name, int age, double height, double weight, Gender gender) {
        this.name = name;
        this.age = age;
        this.height = height;
        this.weight = weight;
        this.gender = gender;
        this.sample = false;
    }
}
