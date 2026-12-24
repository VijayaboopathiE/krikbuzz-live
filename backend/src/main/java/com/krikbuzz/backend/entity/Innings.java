package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(
        name = "innings",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {
                                "match_id",
                                "match_cycle",
                                "innings_number"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Innings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private CricketMatch match;

    @Column(name = "match_cycle", nullable = false)
    private long matchCycle;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "batting_team", nullable = false)
    private String battingTeam;

    @Column(name = "bowling_team", nullable = false)
    private String bowlingTeam;

    @Column(nullable = false)
    private int runs = 0;

    @Column(nullable = false)
    private int wickets = 0;

    @Column(name = "legal_balls", nullable = false)
    private int legalBalls = 0;

    @Column(nullable = false)
    private int extras = 0;

    @Column
    private Integer target;

    @Column(nullable = false)
    private boolean completed = false;

    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false,
            updatable = false)
    private Instant createdAt;

    public String getOvers() {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public double getRunRate() {
        if (legalBalls == 0) {
            return 0.0;
        }

        return Math.round(
                (runs * 6.0 / legalBalls) * 100.0
        ) / 100.0;
    }
}