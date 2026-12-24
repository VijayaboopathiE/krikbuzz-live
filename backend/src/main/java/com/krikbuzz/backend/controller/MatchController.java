package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.dto.BallsResponse;
import com.krikbuzz.backend.dto.InningsResponse;
import com.krikbuzz.backend.dto.MatchResponse;
import com.krikbuzz.backend.service.BallService;
import com.krikbuzz.backend.service.MatchService;
import com.krikbuzz.backend.simulator.BallSimulator;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class MatchController {

    private final MatchService matchService;
    private final BallService ballService;
    private final BallSimulator ballSimulator;

    @GetMapping
    public List<MatchResponse> getAllMatches() {

        return matchService.getAllMatches();
    }

    @GetMapping("/{matchId}")
    public MatchResponse getMatch(
            @PathVariable("matchId") String matchId) {

        return matchService.getMatch(matchId);
    }

    @GetMapping("/{matchId}/scoreboard")
    public List<InningsResponse> getScoreboard(
            @PathVariable("matchId") String matchId) {

        return matchService.getScoreboard(matchId);
    }

    @GetMapping("/{matchId}/balls")
    public BallsResponse getBalls(
            @PathVariable("matchId") String matchId,
            @RequestParam(
                    name = "since",
                    defaultValue = "0"
            ) long since) {

        return ballService.getBalls(matchId, since);
    }

    @PostMapping("/{matchId}/simulate")
    public BallResponse simulateBall(
            @PathVariable("matchId") String matchId) {

        return ballSimulator.simulateBall(matchId);
    }
}