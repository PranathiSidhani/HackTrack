
package com.hacktrack.hackathons.entity;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "hackathons")
@Getter
@Setter
@NoArgsConstructor
public class Hackathon {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "created_by", nullable = false)
    private UUID createdBy;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(length = 100)
    private String domain;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private HackathonMode mode = HackathonMode.ONLINE;

    private String venue;
    private String city;
    private String state;

    @Column(length = 100)
    private String country = "India";

    private String onlineUrl;

    @Column(name = "start_date", nullable = false)
    private OffsetDateTime startDate;

    @Column(name = "end_date", nullable = false)
    private OffsetDateTime endDate;

    @Column(name = "registration_start")
    private OffsetDateTime registrationStart;

    @Column(name = "registration_deadline", nullable = false)
    private OffsetDateTime registrationDeadline;

    @Column(name = "registration_fee", precision = 10, scale = 2)
    private BigDecimal registrationFee = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 3, columnDefinition = "CHAR(3)")
    private String currency = "INR";

    @Column(name = "min_team_size")
    private Integer minTeamSize = 1;

    @Column(name = "max_team_size")
    private Integer maxTeamSize = 4;

    @Column(name = "eligibility_description", columnDefinition = "TEXT")
    private String eligibilityDescription;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private HackathonStatus status = HackathonStatus.DRAFT;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @Column(name = "created_at", insertable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @PrePersist
protected void onCreate() {
    OffsetDateTime now = OffsetDateTime.now();

    if (createdAt == null) {
        createdAt = now;
    }

    updatedAt = now;
}

@PreUpdate
protected void onUpdate() {
    updatedAt = OffsetDateTime.now();
}
}
