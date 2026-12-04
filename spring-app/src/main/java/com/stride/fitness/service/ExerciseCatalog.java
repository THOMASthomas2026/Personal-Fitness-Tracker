package com.stride.fitness.service;

import com.stride.fitness.domain.Aerobic;
import com.stride.fitness.domain.Anaerobic;
import com.stride.fitness.domain.Cycling;
import com.stride.fitness.domain.DailyExercise;
import com.stride.fitness.domain.Fitness;
import com.stride.fitness.domain.Flexibility;
import com.stride.fitness.domain.Muscle;
import com.stride.fitness.domain.Plyometrics;
import com.stride.fitness.domain.PullUp;
import com.stride.fitness.domain.Squat;
import com.stride.fitness.domain.Swimming;
import com.stride.fitness.domain.SwimmingType;
import com.stride.fitness.domain.TaiChi;
import com.stride.fitness.domain.WeightLifting;
import com.stride.fitness.domain.Yoga;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ExerciseCatalog {
    public record Definition(String id, String name, String category, Fitness fitness) {
        public List<String> muscles() {
            return java.util.Arrays.stream(fitness.muscleTargeted())
                .map(Muscle::name)
                .toList();
        }

        public String summary() {
            return switch (id) {
                case "swimming-freestyle", "swimming-butterfly", "swimming-breaststroke" ->
                    "A low-impact aerobic session with stroke-specific muscle targets.";
                case "cycling" -> "Steady aerobic training for the lower body and cardiovascular endurance.";
                case "weightlifting" -> "Resistance training focused on controlled strength and muscle development.";
                case "plyometrics" -> "Explosive movements that build power, balance, and fast muscle activation.";
                case "yoga" -> "A mobility practice combining controlled strength, flexibility, and breathing.";
                case "tai-chi" -> "A slow, balanced practice built around continuous movement and posture.";
                case "squats" -> "A foundational lower-body movement for stability and functional endurance.";
                case "pullups" -> "A compound upper-body movement emphasizing back and arm strength.";
                default -> fitness.description();
            };
        }
    }

    private final List<Definition> exercises = List.of(
        definition("swimming-freestyle", "Swimming · Freestyle", new Swimming(SwimmingType.Freestyle)),
        definition("swimming-butterfly", "Swimming · Butterfly", new Swimming(SwimmingType.ButterflyStroke)),
        definition("swimming-breaststroke", "Swimming · Breaststroke", new Swimming(SwimmingType.Breaststroke)),
        definition("cycling", "Cycling", new Cycling()),
        definition("weightlifting", "Weight lifting", new WeightLifting()),
        definition("plyometrics", "Plyometrics", new Plyometrics()),
        definition("yoga", "Yoga", new Yoga()),
        definition("tai-chi", "Tai Chi", new TaiChi()),
        definition("squats", "Squats", new Squat()),
        definition("pullups", "Pull-ups", new PullUp())
    );

    public List<Definition> all() {
        return exercises;
    }

    public Definition find(String id) {
        return exercises.stream()
            .filter(exercise -> exercise.id().equals(id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown exercise: " + id));
    }

    public List<Definition> search(String category, String muscle, String match, String query) {
        List<Definition> candidates = exercises.stream()
            .filter(exercise -> category == null || category.isBlank()
                || category.equalsIgnoreCase("all")
                || exercise.category().equalsIgnoreCase(category))
            .filter(exercise -> query == null || query.isBlank()
                || (exercise.name() + " " + exercise.category() + " " +
                    String.join(" ", exercise.muscles())).toLowerCase(Locale.ROOT)
                    .contains(query.toLowerCase(Locale.ROOT)))
            .toList();

        if (muscle == null || muscle.isBlank()) {
            return candidates;
        }

        Muscle[] selectedMuscles;
        try {
            selectedMuscles = java.util.Arrays.stream(muscle.split(","))
                .map(String::trim)
                .map(Muscle::valueOf)
                .toArray(Muscle[]::new);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Unknown muscle in filter: " + muscle);
        }
        String normalizedMatch = match == null || match.isBlank()
            ? "any" : match.toLowerCase(Locale.ROOT);
        if (!normalizedMatch.equals("any") && !normalizedMatch.equals("all")) {
            throw new IllegalArgumentException("Muscle match must be 'any' or 'all'.");
        }

        Fitness[] candidateFitness = candidates.stream()
            .map(Definition::fitness)
            .toArray(Fitness[]::new);
        DailyExercise filter = new DailyExercise(candidateFitness,
            new com.stride.fitness.domain.Profile(26, 1.7, 78, com.stride.fitness.domain.Gender.MALE));
        Fitness[] matched = normalizedMatch.equals("all")
            ? filter.getExercises(selectedMuscles)
            : filter.getAllExercises(selectedMuscles);
        if (matched == null) {
            return List.of();
        }

        List<Definition> result = new ArrayList<>();
        for (Fitness fitness : matched) {
            candidates.stream()
                .filter(definition -> definition.fitness() == fitness)
                .findFirst()
                .ifPresent(result::add);
        }
        return result;
    }

    private static Definition definition(String id, String name, Fitness fitness) {
        String category = fitness instanceof Aerobic ? "Aerobic"
            : fitness instanceof Anaerobic ? "Anaerobic"
            : fitness instanceof Flexibility ? "Flexibility"
            : "Endurance";
        return new Definition(id, name, category, fitness);
    }
}
