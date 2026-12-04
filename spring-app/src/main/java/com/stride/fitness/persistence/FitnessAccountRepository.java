package com.stride.fitness.persistence;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FitnessAccountRepository extends JpaRepository<FitnessAccountEntity, Long> {
    Optional<FitnessAccountEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}
