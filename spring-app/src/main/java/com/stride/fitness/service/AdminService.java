package com.stride.fitness.service;

import com.stride.fitness.api.AdminUserRow;
import com.stride.fitness.persistence.AccountRole;
import com.stride.fitness.persistence.AccountStatus;
import com.stride.fitness.persistence.AdminAuditEntity;
import com.stride.fitness.persistence.AdminAuditRepository;
import com.stride.fitness.persistence.FitnessAccountEntity;
import com.stride.fitness.persistence.FitnessAccountRepository;
import com.stride.fitness.persistence.ProfileRepository;
import com.stride.fitness.persistence.WorkoutRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    public record RegistrationPoint(String month, long registrations) {}
    public record StatusCount(String status, long count) {}
    public record WorkoutActivityPoint(LocalDate date, long workouts) {}
    public record AdminAuditView(
        Long id,
        Long actorAccountId,
        String actorEmail,
        Long targetAccountId,
        String targetEmail,
        String action,
        Instant createdAt
    ) {}
    public record OverviewView(
        long totalUsers,
        long activeUsers,
        long suspendedUsers,
        long newUsersThisMonth,
        long totalWorkouts,
        double averageWorkoutsPerUser,
        List<RegistrationPoint> registrations,
        List<StatusCount> accountStatuses,
        List<WorkoutActivityPoint> workoutActivity,
        List<AdminAuditView> recentAdminActions
    ) {}

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);

    private final FitnessAccountRepository accountRepository;
    private final ProfileRepository profileRepository;
    private final WorkoutRepository workoutRepository;
    private final AdminAuditRepository auditRepository;

    public AdminService(
        FitnessAccountRepository accountRepository,
        ProfileRepository profileRepository,
        WorkoutRepository workoutRepository,
        AdminAuditRepository auditRepository
    ) {
        this.accountRepository = accountRepository;
        this.profileRepository = profileRepository;
        this.workoutRepository = workoutRepository;
        this.auditRepository = auditRepository;
    }

    @Transactional(readOnly = true)
    public OverviewView overview() {
        long totalUsers = accountRepository.count();
        long activeUsers = accountRepository.countByStatus(AccountStatus.ACTIVE);
        long suspendedUsers = accountRepository.countByStatus(AccountStatus.SUSPENDED);
        long totalWorkouts = workoutRepository.count();
        YearMonth currentMonth = YearMonth.now(ZoneOffset.UTC);
        List<RegistrationPoint> registrations = new ArrayList<>();
        for (int offset = 11; offset >= 0; offset--) {
            YearMonth month = currentMonth.minusMonths(offset);
            Instant start = month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            Instant end = month.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
            registrations.add(new RegistrationPoint(
                month.format(MONTH_FORMAT),
                accountRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end)
            ));
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        List<WorkoutActivityPoint> workoutActivity = new ArrayList<>();
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            workoutActivity.add(new WorkoutActivityPoint(date, workoutRepository.countByWorkoutDate(date)));
        }
        List<AdminAuditView> recentActions = auditRepository.findTop8ByOrderByCreatedAtDesc().stream()
            .map(AdminService::toAuditView)
            .toList();
        return new OverviewView(
            totalUsers,
            activeUsers,
            suspendedUsers,
            accountRepository.countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                currentMonth.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC),
                currentMonth.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC)
            ),
            totalWorkouts,
            totalUsers == 0 ? 0 : (double) totalWorkouts / totalUsers,
            List.copyOf(registrations),
            List.of(
                new StatusCount(AccountStatus.ACTIVE.name(), activeUsers),
                new StatusCount(AccountStatus.SUSPENDED.name(), suspendedUsers)
            ),
            List.copyOf(workoutActivity),
            recentActions
        );
    }

    @Transactional(readOnly = true)
    public Page<AdminUserRow> users(String query, AccountRole role, AccountStatus status, Pageable pageable) {
        String normalizedQuery = query == null || query.isBlank()
            ? null
            : query.trim().toLowerCase(Locale.ROOT);
        if (normalizedQuery != null && normalizedQuery.length() > 100) {
            throw new IllegalArgumentException("Search text must be 100 characters or fewer.");
        }
        return accountRepository.searchAdminUsers(normalizedQuery, role, status, pageable);
    }

    @Transactional(readOnly = true)
    public AdminUserRow user(long id) {
        FitnessAccountEntity account = findAccount(id);
        String name = profileRepository.findByAccount_Id(id).map(profile -> profile.getName()).orElse("");
        return new AdminUserRow(
            account.getId(),
            name,
            account.getEmail(),
            account.getRole(),
            account.getStatus(),
            account.getCreatedAt(),
            account.getLastLoginAt(),
            workoutRepository.countByAccount_Id(id)
        );
    }

    @Transactional
    public AdminUserRow updateStatus(long actorId, String actorEmail, long targetId, AccountStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Choose a valid account status.");
        }
        FitnessAccountEntity target = findAccount(targetId);
        if (actorId == targetId && status == AccountStatus.SUSPENDED) {
            throw new IllegalArgumentException("You cannot suspend your own administrator account.");
        }
        if (target.getRole() == AccountRole.ADMIN
            && target.getStatus() == AccountStatus.ACTIVE
            && status == AccountStatus.SUSPENDED
            && accountRepository.countByRoleAndStatus(AccountRole.ADMIN, AccountStatus.ACTIVE) <= 1) {
            throw new IllegalArgumentException("The last active administrator cannot be suspended.");
        }
        if (target.getStatus() != status) {
            target.setStatus(status);
            accountRepository.save(target);
            String action = status == AccountStatus.SUSPENDED ? "ACCOUNT_SUSPENDED" : "ACCOUNT_ACTIVATED";
            auditRepository.save(new AdminAuditEntity(
                actorId, actorEmail, target.getId(), target.getEmail(), action));
        }
        return user(targetId);
    }

    @Transactional(readOnly = true)
    public Page<AdminAuditView> audit(Pageable pageable) {
        return auditRepository.findAllByOrderByCreatedAtDesc(pageable).map(AdminService::toAuditView);
    }

    private FitnessAccountEntity findAccount(long id) {
        return accountRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found."));
    }

    private static AdminAuditView toAuditView(AdminAuditEntity entry) {
        return new AdminAuditView(
            entry.getId(),
            entry.getActorAccountId(),
            entry.getActorEmail(),
            entry.getTargetAccountId(),
            entry.getTargetEmail(),
            entry.getAction(),
            entry.getCreatedAt()
        );
    }
}
