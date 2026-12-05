package com.stride.fitness.api;

import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AccountStatus;
import java.time.Instant;

public record AdminUserRow(
    long id,
    String name,
    String email,
    AccountRole role,
    AccountStatus status,
    Instant registeredAt,
    Instant lastLoginAt,
    long workoutCount
) {}
