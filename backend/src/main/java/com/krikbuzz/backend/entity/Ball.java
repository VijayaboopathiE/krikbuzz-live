package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "balls",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"match_id", "seq"}
        ),
        indexes = @Index(
                name = "idx_ball_innings_over",
                columnList = "innings_id, over_number"
        )
)
@Getter
@Setter
@NoArgsConstructor
public class Ball {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private CricketMatch match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @Column(nullable = false)
    private long seq;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_number", nullable = false)
    private int ballNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "batter_id", nullable = false)
    private Player batter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "non_striker_id", nullable = false)
    private Player nonStriker;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bowler_id", nullable = false)
    private Player bowler;

    @Column(name = "bat_runs", nullable = false)
    private int batRuns;

    @Column(name = "extra_runs", nullable = false)
    private int extraRuns;

    @Column(name = "extra_type", nullable = false, length = 20)
    private String extraType = "NONE";

    @Column(nullable = false)
    private boolean wicket;

    @Column(name = "score_after", nullable = false)
    private int scoreAfter;

    @Column(name = "wickets_after", nullable = false)
    private int wicketsAfter;

    @Column(name = "legal_balls_after", nullable = false)
    private int legalBallsAfter;

    @Column(length = 500)
    private String commentary;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public boolean isLegal() {
        return !"WIDE".equals(extraType)
                && !"NO_BALL".equals(extraType);
    }

    public int getTotalRuns() {
        return batRuns + extraRuns;
    }
}