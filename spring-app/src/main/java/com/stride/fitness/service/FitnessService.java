package com.stride.fitness.service;

import com.stride.fitness.domain.DailyExercise;
import com.stride.fitness.domain.Fitness;
import com.stride.fitness.domain.Gender;
import com.stride.fitness.domain.Intensity;
import com.stride.fitness.domain.Profile;
import com.stride.fitness.domain.WeeklyExercise;
import com.stride.fitness.persistence.ProfileEntity;
import com.stride.fitness.persistence.ProfileRepository;
import com.stride.fitness.persistence.FitnessAccountRepository;
import com.stride.fitness.persistence.WorkoutEntity;
import com.stride.fitness.persistence.WorkoutRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FitnessService {
    public record ProfileRequest(String name, Integer age, String gender, Double height, Double weight) {}
    public record ProfileView(String name, int age, String gender, double height, double weight,
                              boolean isSample, double bmi, String bmiLabel, double bmr) {}
    public record ExerciseView(String id, String name, String category, List<String> muscles,
                               String description) {}
    public record WorkoutRequest(String exerciseId, String intensity, Integer duration) {}
    public record GenerateRequest(Integer days, Double weeklyCalorieTarget, String intensity,
                                  List<String> exerciseIds) {}
    public record WeightLossRequest(Double targetWeight, Integer withInDays) {}
    public record WorkoutView(long id, String exerciseId, String exerciseName, String category,
                              List<String> muscles, String intensity, int duration, double calories) {}
    public record DayView(String day, List<WorkoutView> exercises, double calories) {}
    public record WeeklyView(List<DayView> days, double weeklyTarget, double totalCalories) {}
    public record DashboardView(ProfileView profile, List<WorkoutView> daily, List<DayView> week,
                                int calorieTarget, double weeklyTarget, LocalDate today,
                                double dailyCalories, double weeklyCalories) {}

    private static final int DAILY_CALORIE_TARGET = 500;
    private static final double WEEKLY_CALORIE_TARGET = 3500.0;
    private static final List<String> DAYS = List.of(
        "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday");

    private final ProfileRepository profileRepository;
    private final WorkoutRepository workoutRepository;
    private final FitnessAccountRepository accountRepository;
    private final ExerciseCatalog catalog;

    public FitnessService(ProfileRepository profileRepository, WorkoutRepository workoutRepository,
                          FitnessAccountRepository accountRepository, ExerciseCatalog catalog) {
        this.profileRepository = profileRepository;
        this.workoutRepository = workoutRepository;
        this.accountRepository = accountRepository;
        this.catalog = catalog;
    }

    @Transactional
    public DashboardView dashboard(long accountId) {
        ProfileEntity entity = getProfileEntity(accountId);
        Profile profile = toDomainProfile(entity);
        List<WorkoutView> daily = workoutRepository
            .findByAccount_IdAndWorkoutDateOrderByIdAsc(accountId, LocalDate.now()).stream()
            .map(workout -> toWorkoutView(workout, profile))
            .toList();
        List<DayView> week = getWeek(accountId, profile);
        return new DashboardView(
            toProfileView(entity, profile),
            daily,
            week,
            DAILY_CALORIE_TARGET,
            entity.getWeeklyTarget(),
            LocalDate.now(),
            daily.stream().mapToDouble(WorkoutView::calories).sum(),
            week.stream().mapToDouble(DayView::calories).sum()
        );
    }

    @Transactional
    public ProfileView profile(long accountId) {
        ProfileEntity entity = getProfileEntity(accountId);
        return toProfileView(entity, toDomainProfile(entity));
    }

    @Transactional
    public ProfileView updateProfile(long accountId, ProfileRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()
            || request.name().trim().length() > 60) {
            throw new IllegalArgumentException("Enter a name of up to 60 characters.");
        }
        if (request.age() == null || request.age() < 13 || request.age() > 120) {
            throw new IllegalArgumentException("Age must be between 13 and 120.");
        }
        if (request.height() == null || !Double.isFinite(request.height())
            || request.height() < 0.5 || request.height() > 2.5) {
            throw new IllegalArgumentException("Height must be between 0.5 and 2.5 metres.");
        }
        if (request.weight() == null || !Double.isFinite(request.weight())
            || request.weight() < 20 || request.weight() > 300) {
            throw new IllegalArgumentException("Weight must be between 20 and 300 kilograms.");
        }
        Gender gender = parseGender(request.gender());
        ProfileEntity entity = getProfileEntity(accountId);
        entity.update(request.name().trim(), request.age(), request.height(), request.weight(), gender);
        return toProfileView(profileRepository.save(entity), toDomainProfile(entity));
    }

    @Transactional
    public ProfileView resetProfile(long accountId) {
        profileRepository.delete(getProfileEntity(accountId));
        ProfileEntity entity = getProfileEntity(accountId);
        return toProfileView(entity, toDomainProfile(entity));
    }

    @Transactional
    public List<ExerciseView> exercises(String category, String muscle, String match, String query) {
        return catalog.search(category, muscle, match, query).stream()
            .map(definition -> new ExerciseView(
                definition.id(), definition.name(), definition.category(),
                definition.muscles(), definition.summary()))
            .toList();
    }

    @Transactional
    public List<WorkoutView> daily(long accountId) {
        Profile profile = toDomainProfile(getProfileEntity(accountId));
        return workoutRepository
            .findByAccount_IdAndWorkoutDateOrderByIdAsc(accountId, LocalDate.now()).stream()
            .map(workout -> toWorkoutView(workout, profile))
            .toList();
    }

    @Transactional
    public WorkoutView addDaily(long accountId, WorkoutRequest request) {
        return toWorkoutView(createWorkout(accountId, request, LocalDate.now(), null),
            toDomainProfile(getProfileEntity(accountId)));
    }

    @Transactional
    public void removeDaily(long accountId, long id) {
        WorkoutEntity workout = workoutRepository.findByIdAndAccount_Id(id, accountId)
            .orElseThrow(() -> new IllegalArgumentException("Workout not found."));
        if (!LocalDate.now().equals(workout.getWorkoutDate())) {
            throw new IllegalArgumentException("That workout is not in today's session.");
        }
        workoutRepository.delete(workout);
    }

    @Transactional
    public WeeklyView weekly(long accountId) {
        double target = getProfileEntity(accountId).getWeeklyTarget();
        List<DayView> days = getWeek(accountId, toDomainProfile(getProfileEntity(accountId)));
        return new WeeklyView(days, target,
            days.stream().mapToDouble(DayView::calories).sum());
    }

    @Transactional
    public DayView addWeekly(long accountId, String day, WorkoutRequest request) {
        String normalizedDay = normalizeDay(day);
        createWorkout(accountId, request, null, normalizedDay);
        Profile profile = toDomainProfile(getProfileEntity(accountId));
        return dayView(normalizedDay, workoutRepository
            .findByAccount_IdAndPlanDayOrderByIdAsc(accountId, normalizedDay)
            .stream().map(existing -> toWorkoutView(existing, profile)).toList());
    }

    @Transactional
    public void removeWeekly(long accountId, String day, long id) {
        String normalizedDay = normalizeDay(day);
        WorkoutEntity workout = workoutRepository.findByIdAndAccount_Id(id, accountId)
            .orElseThrow(() -> new IllegalArgumentException("Workout not found."));
        if (!normalizedDay.equals(workout.getPlanDay())) {
            throw new IllegalArgumentException("That workout is not planned for " + normalizedDay + ".");
        }
        workoutRepository.delete(workout);
    }

    @Transactional
    public WeeklyView generateWeeklyPlan(long accountId, GenerateRequest request) {
        if (request == null || request.days() == null || request.days() < 1 || request.days() > 7) {
            throw new IllegalArgumentException("Choose between 1 and 7 workout days.");
        }
        if (request.weeklyCalorieTarget() == null || !Double.isFinite(request.weeklyCalorieTarget())
            || request.weeklyCalorieTarget() <= 0) {
            throw new IllegalArgumentException("Weekly calorie target must be greater than zero.");
        }
        if (request.exerciseIds() == null || request.exerciseIds().size() < request.days()) {
            throw new IllegalArgumentException("Select at least one exercise for each planned day.");
        }

        Intensity intensity = parseIntensity(request.intensity());
        Profile profile = toDomainProfile(getProfileEntity(accountId));
        Fitness[] selected = request.exerciseIds().subList(0, request.days()).stream()
            .map(catalog::find)
            .map(ExerciseCatalog.Definition::fitness)
            .toArray(Fitness[]::new);
        WeeklyExercise planner = new WeeklyExercise(
            selected, request.days(), request.weeklyCalorieTarget(), profile);
        DailyExercise[] plans = planner.getWeeklyExercises(intensity);
        if (plans.length != request.days()) {
            throw new IllegalArgumentException("The selected exercises could not produce a weekly plan.");
        }

        workoutRepository.deleteByAccount_IdAndPlanDayIsNotNull(accountId);
        ProfileEntity profileEntity = getProfileEntity(accountId);
        profileEntity.setWeeklyTarget(request.weeklyCalorieTarget());
        profileRepository.save(profileEntity);
        for (int i = 0; i < plans.length; i++) {
            String exerciseId = request.exerciseIds().get(i);
            workoutRepository.save(new WorkoutEntity(
                accountRepository.getReferenceById(accountId), null, DAYS.get(i), exerciseId,
                intensity.name(), plans[i].getDuration()));
        }
        List<DayView> plannedDays = getWeek(accountId, profile);
        return new WeeklyView(plannedDays, request.weeklyCalorieTarget(),
            plannedDays.stream().mapToDouble(DayView::calories).sum());
    }

    @Transactional
    public String targetedCalorieLoss(long accountId, WeightLossRequest request) {
        if (request == null || request.targetWeight() == null
            || !Double.isFinite(request.targetWeight()) || request.targetWeight() <= 0) {
            throw new IllegalArgumentException("Target weight must be greater than zero.");
        }
        if (request.withInDays() == null) {
            throw new IllegalArgumentException("Enter the number of days available.");
        }
        return new WeeklyExercise(new Fitness[0], toDomainProfile(getProfileEntity(accountId)))
            .targetedCalorieLoss(request.targetWeight(), request.withInDays());
    }

    private WorkoutEntity createWorkout(long accountId, WorkoutRequest request, LocalDate date, String day) {
        if (request == null || request.exerciseId() == null) {
            throw new IllegalArgumentException("Choose an exercise.");
        }
        catalog.find(request.exerciseId());
        Intensity intensity = parseIntensity(request.intensity());
        if (request.duration() == null || request.duration() < 1 || request.duration() > 300) {
            throw new IllegalArgumentException("Duration must be between 1 and 300 minutes.");
        }
        return workoutRepository.save(new WorkoutEntity(
            accountRepository.getReferenceById(accountId), date, day,
            request.exerciseId(), intensity.name(), request.duration()));
    }

    private List<DayView> getWeek(long accountId, Profile profile) {
        List<DayView> days = new ArrayList<>();
        for (String day : DAYS) {
            List<WorkoutView> workouts = workoutRepository
                .findByAccount_IdAndPlanDayOrderByIdAsc(accountId, day).stream()
                .map(workout -> toWorkoutView(workout, profile))
                .toList();
            days.add(dayView(day, workouts));
        }
        return days;
    }

    private DayView dayView(String day, List<WorkoutView> workouts) {
        return new DayView(day, workouts, workouts.stream().mapToDouble(WorkoutView::calories).sum());
    }

    private WorkoutView toWorkoutView(WorkoutEntity workout, Profile profile) {
        ExerciseCatalog.Definition exercise = catalog.find(workout.getExerciseId());
        double calories = exercise.fitness().calorieLoss(
            Intensity.valueOf(workout.getIntensity()), profile.getWeight(), workout.getDuration());
        return new WorkoutView(
            workout.getId(), exercise.id(), exercise.name(), exercise.category(),
            exercise.muscles(), workout.getIntensity(), workout.getDuration(), calories);
    }

    private ProfileView toProfileView(ProfileEntity entity, Profile profile) {
        double bmi = profile.calcBMI();
        String bmiLabel = bmi < 18.5 ? "Below range"
            : bmi < 25 ? "In range"
            : bmi < 30 ? "Above range"
            : "High range";
        return new ProfileView(
            entity.getName(), entity.getAge(), entity.getGender().name(), entity.getHeight(),
            entity.getWeight(), entity.isSample(), bmi, bmiLabel, profile.dailyCalorieIntake());
    }

    private Profile toDomainProfile(ProfileEntity entity) {
        return new Profile(entity.getAge(), entity.getHeight(), entity.getWeight(), entity.getGender());
    }

    private ProfileEntity getProfileEntity(long accountId) {
        return profileRepository.findByAccount_Id(accountId).orElseGet(() ->
            profileRepository.save(new ProfileEntity(
                accountRepository.getReferenceById(accountId), "", 26, 1.7, 78,
                WEEKLY_CALORIE_TARGET, Gender.MALE, true)));
    }

    private static Gender parseGender(String value) {
        try {
            return Gender.valueOf(value);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Gender must be MALE or FEMALE.");
        }
    }

    private static Intensity parseIntensity(String value) {
        try {
            return Intensity.valueOf(value);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Intensity must be HIGH, MEDIUM, or LOW.");
        }
    }

    private static String normalizeDay(String day) {
        if (day == null || day.isBlank()) {
            throw new IllegalArgumentException("Choose a day of the week.");
        }
        String normalized = day.substring(0, 1).toUpperCase(Locale.ROOT)
            + day.substring(1).toLowerCase(Locale.ROOT);
        if (!DAYS.contains(normalized)) {
            throw new IllegalArgumentException("Unknown day: " + day);
        }
        return normalized;
    }
}
