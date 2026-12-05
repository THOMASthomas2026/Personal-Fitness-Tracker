package com.stride.fitness.persistence;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAuditEntity, Long> {
    Page<AdminAuditEntity> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<AdminAuditEntity> findTop8ByOrderByCreatedAtDesc();
}
