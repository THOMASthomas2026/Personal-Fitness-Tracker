package com.stride.fitness.persistence;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutRepository extends JpaRepository<WorkoutEntity, Long> {
    List<WorkoutEntity> findByWorkoutDateOrderByIdAsc(LocalDate workoutDate);
    List<WorkoutEntity> findByPlanDayOrderByIdAsc(String planDay);
    void deleteByPlanDayIsNotNull();
}
