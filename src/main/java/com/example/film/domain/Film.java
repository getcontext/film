package com.example.film.domain;

import com.vladmihalcea.hibernate.type.array.StringArrayType;
import org.hibernate.annotations.Type;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.Type;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "film")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Film {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(length = 300, nullable = false)
    private String title;

    private String director;

    private Integer productionYear;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;                // bytes, NFR1 enforced by DB check

    @Column(name = "is_small", nullable = false)
    private Boolean isSmall;               // derived (size < 200 MB)

    /** 0‑Polska‑PISF, 1‑Polska‑other, 2‑Foreign */
    @Column(name = "production_type", nullable = false)
    private Integer productionType;

    /** e.g. ["netflix","youtube"] */
    @Type(StringArrayType.class)
    @Column(name = "availability", columnDefinition = "text[]")
//    @ElementCollection(fetch = FetchType.EAGER)
    private String[] availability;

    @Column(name = "original_file_name")
    private  String originalFileName;

    /** mierny, dobry, wybitny */
    private String userRating;

    private Instant lastUserRating;

    private Integer ranking;               // computed by RankingService

    @Column(name = "created_at", updatable = false)
    private Instant createdAt = Instant.now();

    @UpdateTimestamp
    @Column(name = "updated_at")
    private Instant updatedAt;
}