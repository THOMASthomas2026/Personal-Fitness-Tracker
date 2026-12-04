package com.stride.fitness.api;

import com.stride.fitness.service.FitnessService;
import com.stride.fitness.service.FitnessService.DashboardView;
import com.stride.fitness.service.FitnessService.DayView;
import com.stride.fitness.service.FitnessService.ExerciseView;
import com.stride.fitness.service.FitnessService.GenerateRequest;
import com.stride.fitness.service.FitnessService.ProfileRequest;
import com.stride.fitness.service.FitnessService.ProfileView;
import com.stride.fitness.service.FitnessService.WeeklyView;
import com.stride.fitness.service.FitnessService.WeightLossRequest;
import com.stride.fitness.service.FitnessService.WorkoutRequest;
import com.stride.fitness.service.FitnessService.WorkoutView;
import java.util.List;
import com.stride.fitness.persistence.FitnessAccountEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class FitnessApiController {
    private final FitnessService fitnessService;

    public FitnessApiController(FitnessService fitnessService) {
        this.fitnessService = fitnessService;
    }

    @GetMapping("/health")
    public String health() {
        return "ok";
    }

    @GetMapping("/dashboard")
    public DashboardView dashboard(@AuthenticationPrincipal FitnessAccountEntity account) {
        return fitnessService.dashboard(account.getId());
    }

    @GetMapping("/profile")
    public ProfileView profile(@AuthenticationPrincipal FitnessAccountEntity account) {
        return fitnessService.profile(account.getId());
    }

    @PutMapping("/profile")
    public ProfileView updateProfile(@AuthenticationPrincipal FitnessAccountEntity account,
                                    @RequestBody ProfileRequest request) {
        return fitnessService.updateProfile(account.getId(), request);
    }

    @DeleteMapping("/profile")
    public ProfileView resetProfile(@AuthenticationPrincipal FitnessAccountEntity account) {
        return fitnessService.resetProfile(account.getId());
    }

    @GetMapping("/exercises")
    public List<ExerciseView> exercises(
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String muscle,
        @RequestParam(defaultValue = "any") String match,
        @RequestParam(required = false) String q) {
        return fitnessService.exercises(category, muscle, match, q);
    }

    @GetMapping("/daily")
    public List<WorkoutView> daily(@AuthenticationPrincipal FitnessAccountEntity account) {
        return fitnessService.daily(account.getId());
    }

    @PostMapping("/daily")
    public WorkoutView addDaily(@AuthenticationPrincipal FitnessAccountEntity account,
                                @RequestBody WorkoutRequest request) {
        return fitnessService.addDaily(account.getId(), request);
    }

    @DeleteMapping("/daily/{id}")
    public void removeDaily(@AuthenticationPrincipal FitnessAccountEntity account,
                            @PathVariable long id) {
        fitnessService.removeDaily(account.getId(), id);
    }

    @GetMapping("/weekly")
    public WeeklyView weekly(@AuthenticationPrincipal FitnessAccountEntity account) {
        return fitnessService.weekly(account.getId());
    }

    @PutMapping("/weekly/{day}")
    public DayView addWeekly(@AuthenticationPrincipal FitnessAccountEntity account,
                             @PathVariable String day, @RequestBody WorkoutRequest request) {
        return fitnessService.addWeekly(account.getId(), day, request);
    }

    @DeleteMapping("/weekly/{day}/{id}")
    public void removeWeekly(@AuthenticationPrincipal FitnessAccountEntity account,
                             @PathVariable String day, @PathVariable long id) {
        fitnessService.removeWeekly(account.getId(), day, id);
    }

    @PostMapping("/weekly/generate")
    public WeeklyView generateWeeklyPlan(@AuthenticationPrincipal FitnessAccountEntity account,
                                         @RequestBody GenerateRequest request) {
        return fitnessService.generateWeeklyPlan(account.getId(), request);
    }

    @PostMapping("/weekly/weight-loss")
    public String targetedCalorieLoss(@AuthenticationPrincipal FitnessAccountEntity account,
                                      @RequestBody WeightLossRequest request) {
        return fitnessService.targetedCalorieLoss(account.getId(), request);
    }
}
