package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.dto.BallsResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.repository.BallRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BallService {

    private final BallRepository ballRepository;
    private final MatchService matchService;

    public BallsResponse getBalls(String matchId, long since) {

        if (since < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sequence number cannot be negative"
            );
        }

        matchService.getMatchById(matchId);

        List<BallResponse> balls = ballRepository
                .findByMatch_IdAndSeqGreaterThanOrderBySeqAsc(
                        matchId, since
                )
                .stream()
                .map(this::toBallResponse)
                .toList();

        return new BallsResponse(balls);
    }

    public List<BallResponse> getRecentBalls(String matchId) {

        matchService.getMatchById(matchId);

        return ballRepository
                .findTop10ByMatch_IdOrderBySeqDesc(matchId)
                .stream()
                .map(this::toBallResponse)
                .toList();
    }

    public BallResponse toBallResponse(Ball ball) {

        return new BallResponse(
                "ball",
                ball.getMatch().getId(),
                ball.getInnings().getMatchCycle(),
                ball.getSeq(),
                ball.getInnings().getInningsNumber(),
                ball.getOverNumber(),
                ball.getBallNumber(),
                ball.getBatter().getName(),
                ball.getNonStriker().getName(),
                ball.getBowler().getName(),
                ball.getBatRuns(),
                ball.getExtraRuns(),
                ball.getExtraType(),
                ball.getTotalRuns(),
                ball.isWicket(),
                ball.isLegal(),
                ball.getScoreAfter(),
                ball.getWicketsAfter(),
                ball.getLegalBallsAfter(),
                ball.getCommentary(),
                ball.getCreatedAt()
        );
    }
}