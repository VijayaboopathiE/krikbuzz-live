package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.InningsResponse;
import com.krikbuzz.backend.dto.MatchResponse;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.repository.CricketMatchRepository;
import com.krikbuzz.backend.repository.InningsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MatchService {

    private final CricketMatchRepository matchRepository;
    private final InningsRepository inningsRepository;

    public List<MatchResponse> getAllMatches() {

        return matchRepository.findAll()
                .stream()
                .map(this::toMatchResponse)
                .toList();
    }

    public CricketMatch getMatchById(String matchId) {

        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Match not found"
                ));
    }

    public MatchResponse getMatch(String matchId) {

        CricketMatch match = getMatchById(matchId);

        return toMatchResponse(match);
    }

    public List<InningsResponse> getScoreboard(String matchId) {

        CricketMatch match = getMatchById(matchId);

        return inningsRepository
                .findByMatch_IdAndMatchCycleOrderByInningsNumberAsc(
                        matchId,
                        match.getMatchCycle()
                )
                .stream()
                .map(this::toInningsResponse)
                .toList();
    }

    public MatchResponse toMatchResponse(CricketMatch match) {

        return new MatchResponse(
                match.getId(),
                match.getTeamA(),
                match.getTeamB(),
                match.getMatchType(),
                match.getVenue(),
                match.getTotalOvers(),
                match.getCurrentInnings(),
                match.getStatus(),
                match.getLastSequence(),
                match.getMatchCycle()
        );
    }

    public InningsResponse toInningsResponse(Innings innings) {

        return new InningsResponse(
                innings.getId(),
                innings.getInningsNumber(),
                innings.getBattingTeam(),
                innings.getBowlingTeam(),
                innings.getRuns(),
                innings.getWickets(),
                innings.getLegalBalls(),
                innings.getExtras(),
                innings.getOvers(),
                innings.getRunRate(),
                innings.getTarget(),
                innings.isCompleted()
        );
    }
}