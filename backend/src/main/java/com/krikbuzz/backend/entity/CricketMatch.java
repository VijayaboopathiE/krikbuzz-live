package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "matches")
@Getter
@Setter
@NoArgsConstructor
public class CricketMatch {

    @Id
    @Column(length = 50)
    private String id;

    @Column(name = "team_a", nullable = false)
    private String teamA;

    @Column(name = "team_b", nullable = false)
    private String teamB;

    @Column(name = "match_type", nullable = false)
    private String matchType;

    @Column(nullable = false)
    private String venue;

    @Column(name = "total_overs", nullable = false)
    private int totalOvers;

    @Column(name = "current_innings", nullable = false)
    private int currentInnings = 1;

    @Column(nullable = false)
    private String status = "LIVE";

    @Column(name = "last_sequence", nullable = false)
    private long lastSequence = 0;

    @Column(name = "match_cycle", nullable = false)
    private long matchCycle = 1;

    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;
}