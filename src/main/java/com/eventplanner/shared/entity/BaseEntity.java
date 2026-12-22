package com.eventplanner.shared.entity;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Base JPA superclass providing surrogate primary key and audit timestamps
 * standardized to the {@code Africa/Dar_es_Salaam} business time zone.
 */
@MappedSuperclass
public abstract class BaseEntity {

    public static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Dar_es_Salaam");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    /** Initializes creation and modification timestamps prior to initial persistence. */
    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(BUSINESS_ZONE);
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Updates the modification timestamp prior to entity update. */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(BUSINESS_ZONE);
    }
}
