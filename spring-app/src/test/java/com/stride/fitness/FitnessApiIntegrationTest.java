package com.stride.fitness;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.persistence.FitnessAccountRepository;
import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AccountStatus;
import com.stride.fitness.persistence.AdminAuditRepository;
import com.stride.fitness.persistence.ProfileRepository;
import com.stride.fitness.persistence.WorkoutRepository;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest
@AutoConfigureMockMvc
class FitnessApiIntegrationTest {
    private static final String EMAIL = "runner@example.com";
    private static final String PASSWORD = "long-test-password";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProfileRepository profileRepository;

    @Autowired
    private WorkoutRepository workoutRepository;

    @Autowired
    private FitnessAccountRepository accountRepository;

    @Autowired
    private AdminAuditRepository auditRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    private Cookie sessionCookie;
    private String csrfToken;

    @BeforeEach
    void clearDatabaseAndAuthenticate() throws Exception {
        auditRepository.deleteAll();
        workoutRepository.deleteAll();
        profileRepository.deleteAll();
        accountRepository.deleteAll();
        accountRepository.saveAndFlush(new FitnessAccountEntity(EMAIL, passwordEncoder.encode(PASSWORD)));
        csrfToken = objectMapper.readTree(mockMvc.perform(get("/api/auth/csrf"))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString()).get("token").asText();
        MvcResult login = mockMvc.perform(withCsrf(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", EMAIL, "password", PASSWORD)))))
            .andExpect(status().isOk())
            .andReturn();
        sessionCookie = login.getResponse().getCookie("SESSION");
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
    void standaloneAuthenticationPlaceholderPagesArePublic() throws Exception {
        mockMvc.perform(get("/login.html"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign in | Stride")));
        mockMvc.perform(get("/register.html"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("Create account | Stride")));
    }

    @Test
    void profileAndDailyCaloriesUseTheAssignmentCalculations() throws Exception {
        perform(put("/api/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Casey","age":30,"gender":"MALE","height":1.8,"weight":80}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bmi").value(80.0 / (1.8 * 1.8)))
            .andExpect(jsonPath("$.bmr").value(closeTo(1864.36, 0.001)));

        perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":30}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.calories").value(340.0))
            .andExpect(jsonPath("$.exerciseName").value("Cycling"));

        perform(get("/api/dashboard"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.dailyCalories").value(340.0))
            .andExpect(jsonPath("$.profile.name").value("Casey"));
    }

    @Test
    void invalidWorkoutDurationReturnsAClientError() throws Exception {
        perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":0}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Duration must be between 1 and 300 minutes."));
    }

    @Test
    void femaleBmrAndProfileResetUseTheExistingProfileBehavior() throws Exception {
        perform(put("/api/profile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Riley","age":40,"gender":"FEMALE","height":1.65,"weight":62.7}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.bmr").value(closeTo(
                655.1 + (9.563 * 62.7) + (1.85 * 165) - (4.676 * 40), 0.001)));

        perform(delete("/api/profile"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.isSample").value(true))
            .andExpect(jsonPath("$.gender").value("MALE"));
    }

    @Test
    void weeklyGenerationUsesTheOriginalWeeklyPlannerAndPersistsThePlan() throws Exception {
        perform(post("/api/weekly/generate")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"days":7,"weeklyCalorieTarget":3500,"intensity":"LOW",
                     "exerciseIds":["cycling","yoga","squats","pullups","tai-chi","weightlifting","plyometrics"]}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.days", hasSize(7)))
            .andExpect(jsonPath("$.days[0].exercises[0].duration").value(96))
            .andExpect(jsonPath("$.weeklyTarget").value(3500.0));

        perform(get("/api/weekly"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.days", hasSize(7)))
            .andExpect(jsonPath("$.days[0].exercises", hasSize(1)))
            .andExpect(jsonPath("$.weeklyTarget").value(3500.0));
    }

    @Test
    void weeklyEntriesCanBeRemovedOnlyFromTheirDay() throws Exception {
        MvcResult added = perform(put("/api/weekly/Monday")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"LOW","duration":30}
                    """))
            .andExpect(status().isOk())
            .andReturn();
        long id = objectMapper.readTree(added.getResponse().getContentAsString(StandardCharsets.UTF_8))
            .get("exercises").get(0).get("id").asLong();

        perform(delete("/api/weekly/Tuesday/{id}", id))
            .andExpect(status().isBadRequest());
        perform(delete("/api/weekly/Monday/{id}", id))
            .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedUsersCannotReadPersonalFitnessData() throws Exception {
        mockMvc.perform(get("/api/dashboard"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void logoutInvalidatesThePersistedSession() throws Exception {
        perform(post("/api/auth/logout"))
            .andExpect(status().isNoContent());
        mockMvc.perform(authenticated(get("/api/dashboard"), sessionCookie))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void accountsCannotReadOrRemoveAnotherUsersWorkouts() throws Exception {
        MvcResult created = perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":30}
                    """))
            .andExpect(status().isOk())
            .andReturn();
        long workoutId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        FitnessAccountEntity otherAccount = accountRepository.saveAndFlush(
            new FitnessAccountEntity("other@example.com", passwordEncoder.encode(PASSWORD)));
        Cookie otherSession = login(otherAccount.getEmail(), PASSWORD);

        mockMvc.perform(authenticated(get("/api/daily"), otherSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(0)));
        mockMvc.perform(authenticated(delete("/api/daily/{id}", workoutId), otherSession))
            .andExpect(status().isBadRequest());
        perform(get("/api/daily")).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void registrationStoresOnlyAnEncodedPasswordAndDuplicateEmailIsRejected() throws Exception {
        mockMvc.perform(withCsrf(
                post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(
                        Map.of("email", "new@example.com", "password", PASSWORD, "role", "ADMIN")))))
            .andExpect(status().isCreated());

        FitnessAccountEntity registered = accountRepository.findByEmailIgnoreCase("new@example.com").orElseThrow();
        org.junit.jupiter.api.Assertions.assertNotEquals(PASSWORD, registered.getPassword());
        org.junit.jupiter.api.Assertions.assertEquals(AccountRole.USER, registered.getRole());
        mockMvc.perform(withCsrf(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    Map.of("email", "NEW@example.com", "password", PASSWORD)))))
            .andExpect(status().isConflict());
    }

    @Test
    void regularUsersCannotAccessAdminPagesOrEndpoints() throws Exception {
        mockMvc.perform(authenticated(get("/api/admin/overview"), sessionCookie))
            .andExpect(status().isForbidden());
        mockMvc.perform(authenticated(get("/admin"), sessionCookie))
            .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/overview"))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/admin"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void administratorCanInspectAndManageUsersWithAuditedStatusChanges() throws Exception {
        FitnessAccountEntity administrator = accountRepository.saveAndFlush(
            new FitnessAccountEntity("admin@example.com", passwordEncoder.encode(PASSWORD), AccountRole.ADMIN));
        accountRepository.saveAndFlush(
            new FitnessAccountEntity("extra@example.com", passwordEncoder.encode(PASSWORD)));
        Cookie adminSession = login(administrator.getEmail(), PASSWORD);

        perform(post("/api/daily")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"exerciseId":"cycling","intensity":"MEDIUM","duration":30}
                    """))
            .andExpect(status().isOk());

        mockMvc.perform(authenticated(get("/api/auth/me"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"));
        mockMvc.perform(authenticated(get("/api/admin/overview"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalUsers").value(3))
            .andExpect(jsonPath("$.activeUsers").value(3))
            .andExpect(jsonPath("$.suspendedUsers").value(0))
            .andExpect(jsonPath("$.totalWorkouts").value(1))
            .andExpect(jsonPath("$.averageWorkoutsPerUser").value(closeTo(1.0 / 3, 0.001)))
            .andExpect(jsonPath("$.registrations", hasSize(12)))
            .andExpect(jsonPath("$.workoutActivity", hasSize(7)));
        mockMvc.perform(authenticated(get("/admin"), adminSession))
            .andExpect(status().isOk());
        mockMvc.perform(authenticated(get("/api/admin/users")
                .param("role", "USER")
                .param("status", "ACTIVE")
                .param("q", "RUNNER")
                .param("size", "1")
                .param("sort", "createdAt")
                .param("direction", "desc"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].email").value(EMAIL))
            .andExpect(jsonPath("$.content[0].workoutCount").value(1))
            .andExpect(jsonPath("$.content[0].weight").doesNotExist());
        mockMvc.perform(authenticated(get("/api/admin/users")
                .param("role", "USER")
                .param("status", "ACTIVE")
                .param("size", "1")
                .param("sort", "createdAt")
                .param("direction", "asc"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.content[0].email").value(EMAIL));
        mockMvc.perform(authenticated(get("/api/admin/users")
                .param("role", "USER")
                .param("status", "ACTIVE")
                .param("page", "1")
                .param("size", "1")
                .param("sort", "createdAt")
                .param("direction", "asc"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].email").value("extra@example.com"));
        mockMvc.perform(authenticated(get("/api/admin/users/{id}", accountRepository
                .findByEmailIgnoreCase(EMAIL).orElseThrow().getId()), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(EMAIL))
            .andExpect(jsonPath("$.workoutCount").value(1))
            .andExpect(jsonPath("$.weight").doesNotExist());

        long userId = accountRepository.findByEmailIgnoreCase(EMAIL).orElseThrow().getId();
        mockMvc.perform(authenticated(patch("/api/admin/users/{id}/status", administrator.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SUSPENDED\"}"), adminSession))
            .andExpect(status().isBadRequest());
        mockMvc.perform(authenticated(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/admin/users/{id}/status", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SUSPENDED\"}"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SUSPENDED"));
        mockMvc.perform(authenticated(get("/api/dashboard"), sessionCookie))
            .andExpect(status().isForbidden());
        mockMvc.perform(authenticated(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .patch("/api/admin/users/{id}/status", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACTIVE\"}"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("ACTIVE"));
        mockMvc.perform(authenticated(get("/api/dashboard"), sessionCookie))
            .andExpect(status().isUnauthorized());
        mockMvc.perform(authenticated(get("/api/admin/audit"), adminSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content[0].action").value("ACCOUNT_ACTIVATED"));
        org.junit.jupiter.api.Assertions.assertEquals(2, auditRepository.count());
    }

    private Cookie login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(withCsrf(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password)))))
            .andExpect(status().isOk())
            .andReturn();
        return result.getResponse().getCookie("SESSION");
    }

    private org.springframework.test.web.servlet.ResultActions perform(
        MockHttpServletRequestBuilder request
    ) throws Exception {
        return mockMvc.perform(authenticated(request, sessionCookie));
    }

    private MockHttpServletRequestBuilder withCsrf(MockHttpServletRequestBuilder request) {
        return request.cookie(new Cookie("XSRF-TOKEN", csrfToken)).header("X-XSRF-TOKEN", csrfToken);
    }

    private MockHttpServletRequestBuilder authenticated(
        MockHttpServletRequestBuilder request,
        Cookie sessionCookie
    ) {
        return withCsrf(request).cookie(sessionCookie);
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
