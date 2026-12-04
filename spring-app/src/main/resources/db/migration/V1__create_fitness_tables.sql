CREATE TABLE fitness_account (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE fitness_profile (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL UNIQUE REFERENCES fitness_account (id) ON DELETE CASCADE,
    name VARCHAR(60) NOT NULL,
    age INTEGER NOT NULL,
    height DOUBLE PRECISION NOT NULL,
    weight DOUBLE PRECISION NOT NULL,
    weekly_target DOUBLE PRECISION NOT NULL,
    gender VARCHAR(10) NOT NULL,
    sample_profile BOOLEAN NOT NULL
);

CREATE TABLE fitness_workout (
    id BIGSERIAL PRIMARY KEY,
    account_id BIGINT NOT NULL REFERENCES fitness_account (id) ON DELETE CASCADE,
    workout_date DATE,
    plan_day VARCHAR(12),
    exercise_id VARCHAR(64) NOT NULL,
    intensity VARCHAR(10) NOT NULL,
    duration INTEGER NOT NULL
);

CREATE INDEX fitness_workout_account_date_idx
    ON fitness_workout (account_id, workout_date);
CREATE INDEX fitness_workout_account_plan_day_idx
    ON fitness_workout (account_id, plan_day);
