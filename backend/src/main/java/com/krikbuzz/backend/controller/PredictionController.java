package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.LeaderboardResponse;
import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.dto.PredictionResponse;
import com.krikbuzz.backend.service.LeaderboardService;
import com.krikbuzz.backend.service.PredictionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class PredictionController {

    private final PredictionService predictionService;
    private final LeaderboardService leaderboardService;

    @PostMapping("/{matchId}/predictions")
    public PredictionResponse createPrediction(
            @PathVariable("matchId") String matchId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody PredictionRequest request) {

        Long userId = Long.parseLong(jwt.getSubject());

        return predictionService.createPrediction(
                matchId,
                userId,
                request
        );
    }

    @GetMapping("/{matchId}/leaderboard")
    public List<LeaderboardResponse> getLeaderboard(
            @PathVariable("matchId") String matchId) {

        return leaderboardService.getLeaderboard(matchId);
    }
}