package com.stride.fitness.persistence;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkoutRepository extends JpaRepository<WorkoutEntity, Long> {
    List<WorkoutEntity> findByAccount_IdAndWorkoutDateOrderByIdAsc(Long accountId, LocalDate workoutDate);
    List<WorkoutEntity> findByAccount_IdAndPlanDayOrderByIdAsc(Long accountId, String planDay);
    java.util.Optional<WorkoutEntity> findByIdAndAccount_Id(Long id, Long accountId);
    void deleteByAccount_IdAndPlanDayIsNotNull(Long accountId);
    long countByWorkoutDate(LocalDate workoutDate);
    long countByAccount_Id(Long accountId);
}
