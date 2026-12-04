package com.stride.fitness;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stride.fitness.persistence.ProfileRepository;
import com.stride.fitness.persistence.WorkoutRepository;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class FitnessApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private WorkoutRepository workoutRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void clearDatabase() {
        workoutRepository.deleteAll();
        profileRepository.deleteAll();
    }

    @Test
    void exerciseLibraryReflectsTheJavaTypesAndMuscleTargets() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/exercises"))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode exercises = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
        org.junit.jupiter.api.Assertions.assertEquals(10, exercises.size());
        JsonNode butterfly = findById(exercises, "swimming-butterfly");
        org.junit.jupiter.api.Assertions.assertEquals("Aerobic", butterfly.get("category").asText());
        org.junit.jupiter.api.Assertions.assertTrue(
            contains(butterfly.get("muscles"), "Abs"));
        org.junit.jupiter.api.Assertions.assertEquals(
            "Anaerobic", findById(exercises, "weightlifting").get("category").asText());

        MvcResult allMusclesResult = mockMvc.perform(get("/api/exercises")
                .param("muscle", "Abs,Back")
                .param("match", "all"))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode allMuscles = objectMapper.readTree(
            allMusclesResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        org.junit.jupiter.api.Assertions.assertEquals(2, allMuscles.size());
    }

    @Test
    void profileAndDailyCaloriesUseTheAssignmentCalculations() throws Exception {
        mockMvc.perform(put("/api/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Casey","age":30,"gender":"MALE","height":1.8,"weight":80}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bmi").value(80.0 / (1.8 * 1.8)))
            .andExpect(jsonPath("$.bmr").value(closeTo(1864.36, 0.001)));

        mockMvc.perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":30}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.calories").value(340.0))
            .andExpect(jsonPath("$.exerciseName").value("Cycling"));

        mockMvc.perform(get("/api/dashboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dailyCalories").value(340.0))
            .andExpect(jsonPath("$.profile.name").value("Casey"));
    }

    @Test
    void invalidWorkoutDurationReturnsAClientError() throws Exception {
        mockMvc.perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":0}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Duration must be between 1 and 300 minutes."));
    }

    @Test
    void femaleBmrAndProfileResetUseTheExistingProfileBehavior() throws Exception {
        mockMvc.perform(put("/api/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Riley","age":40,"gender":"FEMALE","height":1.65,"weight":62.7}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bmr").value(closeTo(
                655.1 + (9.563 * 62.7) + (1.85 * 165) - (4.676 * 40), 0.001)));

        mockMvc.perform(delete("/api/profile"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.isSample").value(true))
            .andExpect(jsonPath("$.gender").value("MALE"));
    }

    @Test
    void weeklyGenerationUsesTheOriginalWeeklyPlannerAndPersistsThePlan() throws Exception {
        mockMvc.perform(post("/api/weekly/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"days":7,"weeklyCalorieTarget":3500,"intensity":"LOW",
                     "exerciseIds":["cycling","yoga","squats","pullups","tai-chi","weightlifting","plyometrics"]}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.days", hasSize(7)))
            .andExpect(jsonPath("$.days[0].exercises[0].duration").value(96))
            .andExpect(jsonPath("$.weeklyTarget").value(3500.0));

        mockMvc.perform(get("/api/weekly"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.days", hasSize(7)))
            .andExpect(jsonPath("$.days[0].exercises", hasSize(1)))
            .andExpect(jsonPath("$.weeklyTarget").value(3500.0));
    }

    @Test
    void weeklyEntriesCanBeRemovedOnlyFromTheirDay() throws Exception {
        MvcResult added = mockMvc.perform(put("/api/weekly/Monday")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"LOW","duration":30}
                    """))
            .andExpect(status().isOk())
            .andReturn();
        long id = objectMapper.readTree(added.getResponse().getContentAsString(StandardCharsets.UTF_8))
            .get("exercises").get(0).get("id").asLong();

        mockMvc.perform(delete("/api/weekly/Tuesday/{id}", id))
            .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/weekly/Monday/{id}", id))
            .andExpect(status().isOk());
    }

    private static JsonNode findById(JsonNode exercises, String id) {
        for (JsonNode exercise : exercises) {
            if (id.equals(exercise.get("id").asText())) {
                return exercise;
            }
        }
        throw new AssertionError("Exercise not found: " + id);
    }

    private static boolean contains(JsonNode values, String expected) {
        for (JsonNode value : values) {
            if (expected.equals(value.asText())) {
                return true;
            }
        }
        return false;
    }
}
