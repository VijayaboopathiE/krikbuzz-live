package com.krikbuzz.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BallResponse {

    private String type = "ball";

    private String matchId;

    private long matchCycle;

    private long seq;

    private int innings;

    private int over;

    private int ball;

    private String batter;

    private String nonStriker;

    private String bowler;

    private int batRuns;

    private int extraRuns;

    private String extraType;

    private int totalRuns;

    private boolean wicket;

    private boolean legal;

    private int scoreAfter;

    private int wicketsAfter;

    private int legalBallsAfter;

    private String commentary;

    private Instant createdAt;
}