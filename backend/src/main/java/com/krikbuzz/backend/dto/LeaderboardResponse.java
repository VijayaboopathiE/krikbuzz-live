package com.krikbuzz.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LeaderboardResponse {

    private Long userId;

    private String name;

    private long totalPoints;

    private long correctPredictions;

    private long totalPredictions;

    private int rank;
}