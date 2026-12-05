package com.stride.fitness.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "admin_audit")
public class AdminAuditEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "actor_account_id")
    private Long actorAccountId;

    @Column(name = "actor_email", nullable = false, length = 254)
    private String actorEmail;

    @Column(name = "target_account_id")
    private Long targetAccountId;

    @Column(name = "target_email", nullable = false, length = 254)
    private String targetEmail;

    @Column(nullable = false, length = 32)
    private String action;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AdminAuditEntity() {
    }

    public AdminAuditEntity(
        Long actorAccountId,
        String actorEmail,
        Long targetAccountId,
        String targetEmail,
        String action
    ) {
        this.actorAccountId = actorAccountId;
        this.actorEmail = actorEmail;
        this.targetAccountId = targetAccountId;
        this.targetEmail = targetEmail;
        this.action = action;
    }

    @PrePersist
    void setCreatedAt() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getActorAccountId() {
        return actorAccountId;
    }

    public String getActorEmail() {
        return actorEmail;
    }

    public Long getTargetAccountId() {
        return targetAccountId;
    }

    public String getTargetEmail() {
        return targetEmail;
    }

    public String getAction() {
        return action;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
