package com.stride.fitness.persistence;

import com.stride.fitness.api.AdminUserRow;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface FitnessAccountRepository extends JpaRepository<FitnessAccountEntity, Long> {
    Optional<FitnessAccountEntity> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(AccountRole role);
    long countByStatus(AccountStatus status);
    long countByRoleAndStatus(AccountRole role, AccountStatus status);
    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

    @Query(
        value = """
            select new com.stride.fitness.api.AdminUserRow(
                a.id, coalesce(p.name, ''), a.email, a.role, a.status, a.createdAt, a.lastLoginAt,
                (select count(w) from WorkoutEntity w where w.account.id = a.id)
            )
            from FitnessAccountEntity a
            left join ProfileEntity p on p.account = a
            where (:query is null or lower(a.email) like concat('%', :query, '%')
                or lower(coalesce(p.name, '')) like concat('%', :query, '%'))
                and (:role is null or a.role = :role)
                and (:status is null or a.status = :status)
            """,
        countQuery = """
            select count(a)
            from FitnessAccountEntity a
            left join ProfileEntity p on p.account = a
            where (:query is null or lower(a.email) like concat('%', :query, '%')
                or lower(coalesce(p.name, '')) like concat('%', :query, '%'))
                and (:role is null or a.role = :role)
                and (:status is null or a.status = :status)
            """
    )
    Page<AdminUserRow> searchAdminUsers(
        @Param("query") String query,
        @Param("role") AccountRole role,
        @Param("status") AccountStatus status,
        Pageable pageable
    );
}
