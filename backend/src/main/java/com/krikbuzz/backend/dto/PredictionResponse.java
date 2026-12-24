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
public class PredictionResponse {

    private Long id;

    private String matchId;

    private int innings;

    private int over;

    private String bucket;

    private Integer points;

    private Instant createdAt;
}