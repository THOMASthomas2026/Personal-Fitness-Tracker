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
    public DashboardView dashboard() {
        return fitnessService.dashboard();
    }

    @GetMapping("/profile")
    public ProfileView profile() {
        return fitnessService.profile();
    }

    @PutMapping("/profile")
    public ProfileView updateProfile(@RequestBody ProfileRequest request) {
        return fitnessService.updateProfile(request);
    }

    @DeleteMapping("/profile")
    public ProfileView resetProfile() {
        return fitnessService.resetProfile();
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
    public List<WorkoutView> daily() {
        return fitnessService.daily();
    }

    @PostMapping("/daily")
    public WorkoutView addDaily(@RequestBody WorkoutRequest request) {
        return fitnessService.addDaily(request);
    }

    @DeleteMapping("/daily/{id}")
    public void removeDaily(@PathVariable long id) {
        fitnessService.removeDaily(id);
    }

    @GetMapping("/weekly")
    public WeeklyView weekly() {
        return fitnessService.weekly();
    }

    @PutMapping("/weekly/{day}")
    public DayView addWeekly(@PathVariable String day, @RequestBody WorkoutRequest request) {
        return fitnessService.addWeekly(day, request);
    }

    @DeleteMapping("/weekly/{day}/{id}")
    public void removeWeekly(@PathVariable String day, @PathVariable long id) {
        fitnessService.removeWeekly(day, id);
    }

    @PostMapping("/weekly/generate")
    public WeeklyView generateWeeklyPlan(@RequestBody GenerateRequest request) {
        return fitnessService.generateWeeklyPlan(request);
    }

    @PostMapping("/weekly/weight-loss")
    public String targetedCalorieLoss(@RequestBody WeightLossRequest request) {
        return fitnessService.targetedCalorieLoss(request);
    }
}
