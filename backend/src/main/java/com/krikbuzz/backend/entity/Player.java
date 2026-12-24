package com.krikbuzz.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "players",
        uniqueConstraints = {
                @UniqueConstraint(
                        columnNames = {
                                "match_id",
                                "team_name",
                                "batting_order"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Player {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private CricketMatch match;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "team_name", nullable = false)
    private String teamName;

    @Column(name = "player_role", nullable = false)
    private String playerRole;

    @Column(name = "batting_order", nullable = false)
    private int battingOrder;

    @Column(name = "is_captain", nullable = false)
    private boolean captain = false;

    @Column(name = "is_wicket_keeper", nullable = false)
    private boolean wicketKeeper = false;
}