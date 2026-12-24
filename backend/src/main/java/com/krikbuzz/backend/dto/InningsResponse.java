package com.krikbuzz.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InningsResponse {

    private Long id;

    private int inningsNumber;

    private String battingTeam;

    private String bowlingTeam;

    private int runs;

    private int wickets;

    private int legalBalls;

    private int extras;

    private String overs;

    private double runRate;

    private Integer target;

    private boolean completed;
}