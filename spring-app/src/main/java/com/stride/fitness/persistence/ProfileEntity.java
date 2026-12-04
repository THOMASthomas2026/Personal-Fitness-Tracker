package com.stride.fitness.persistence;

import com.stride.fitness.domain.Gender;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "fitness_profile")
public class ProfileEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private FitnessAccountEntity account;
    @Column(nullable = false, length = 60)
    private String name;
    @Column(nullable = false)
    private int age;
    @Column(nullable = false)
    private double height;
    @Column(nullable = false)
    private double weight;
    @Column(name = "weekly_target", nullable = false)
    private double weeklyTarget;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;
    @Column(name = "sample_profile", nullable = false)
    private boolean sample;

    protected ProfileEntity() {
    }

    public ProfileEntity(FitnessAccountEntity account, String name, int age, double height,
                         double weight, double weeklyTarget, Gender gender, boolean sample) {
        this.account = account;
        this.name = name;
        this.age = age;
        this.height = height;
        this.weight = weight;
        this.weeklyTarget = weeklyTarget;
        this.gender = gender;
        this.sample = sample;
    }

    public Long getId() { return id; }
    public FitnessAccountEntity getAccount() { return account; }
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
