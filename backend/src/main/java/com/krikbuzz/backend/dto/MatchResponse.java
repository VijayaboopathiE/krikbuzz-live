package com.krikbuzz.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MatchResponse {

    private String id;

    private String teamA;

    private String teamB;

    private String matchType;

    private String venue;

    private int totalOvers;

    private int currentInnings;

    private String status;

    private long lastSequence;

    private long matchCycle;
}