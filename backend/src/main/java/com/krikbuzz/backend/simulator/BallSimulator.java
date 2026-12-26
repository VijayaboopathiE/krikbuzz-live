package com.krikbuzz.backend.simulator;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.entity.*;
import com.krikbuzz.backend.repository.*;
import com.krikbuzz.backend.service.BallService;
import com.krikbuzz.backend.service.CommentaryService;
import com.krikbuzz.backend.service.PredictionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class BallSimulator {

    private final BallRepository ballRepository;
    private final InningsRepository inningsRepository;
    private final PlayerRepository playerRepository;

    private final BallService ballService;
    private final PredictionService predictionService;
    private final CommentaryService commentaryService;

    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;
    private final ApplicationEventPublisher eventPublisher;

    public synchronized BallResponse simulateBall(String matchId) {

        BallGenerated result = Objects.requireNonNull(
                transactionTemplate.execute(
                        status -> generateBall(matchId)
                )
        );

        eventPublisher.publishEvent(result);

        commentaryService.generateCommentary(
                result.ballId(),
                result.ball()
        );

        return result.ball();
    }

    private BallGenerated generateBall(String matchId) {

        CricketMatch match = entityManager.find(
                CricketMatch.class,
                matchId,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (match == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Match not found"
            );
        }

        if (!"LIVE".equals(match.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Match is not live"
            );
        }

        Innings innings = inningsRepository
                .findByMatch_IdAndMatchCycleAndInningsNumber(
                        matchId,
                        match.getMatchCycle(),
                        match.getCurrentInnings()
                )
                .orElseThrow(() -> new IllegalStateException(
                        "Current innings not found"
                ));

        List<Player> battingTeam = playerRepository
                .findByMatch_IdAndTeamNameOrderByBattingOrderAsc(
                        matchId,
                        innings.getBattingTeam()
                );

        List<Player> bowlingTeam = playerRepository
                .findByMatch_IdAndTeamNameOrderByBattingOrderAsc(
                        matchId,
                        innings.getBowlingTeam()
                );

        int overNumber = innings.getLegalBalls() / 6 + 1;

        int ballNumber = innings.getLegalBalls() % 6 + 1;

        Ball previousBall = ballRepository
                .findTopByMatch_IdOrderBySeqDesc(matchId)
                .filter(ball -> ball.getInnings().getId()
                        .equals(innings.getId()))
                .orElse(null);

        Player[] batters = determineBatters(
                battingTeam,
                innings,
                previousBall
        );

        Player bowler = selectBowler(
                bowlingTeam,
                overNumber
        );

        Ball ball = new Ball();

        ball.setMatch(match);
        ball.setInnings(innings);
        ball.setSeq(match.getLastSequence() + 1);
        ball.setOverNumber(overNumber);
        ball.setBallNumber(ballNumber);

        ball.setBatter(batters[0]);
        ball.setNonStriker(batters[1]);
        ball.setBowler(bowler);

        generateOutcome(ball, previousBall);

        updateScore(innings, ball);

        match.setLastSequence(ball.getSeq());

        ball.setScoreAfter(innings.getRuns());
        ball.setWicketsAfter(innings.getWickets());
        ball.setLegalBallsAfter(innings.getLegalBalls());

        Ball savedBall = ballRepository.save(ball);

        boolean overCompleted =
                ball.isLegal()
                        && innings.getLegalBalls() % 6 == 0;

        if (overCompleted) {

            predictionService.scoreOver(
                    innings,
                    overNumber
            );
        }

        boolean inningsCompleted =
                isInningsCompleted(match, innings);

        if (inningsCompleted) {

            innings.setCompleted(true);

            if (innings.getInningsNumber() == 1) {

                createSecondInnings(match, innings);

            } else {

                restartMatch(match);
            }
        }

        BallResponse response =
                ballService.toBallResponse(savedBall);

        return new BallGenerated(
                savedBall.getId(),
                response,
                overCompleted,
                inningsCompleted
        );
    }

    private void generateOutcome(
            Ball ball,
            Ball previousBall) {

        int random = ThreadLocalRandom.current()
                .nextInt(100);

        boolean freeHit = previousBall != null
                && "NO_BALL".equals(
                previousBall.getExtraType()
        );

        ball.setBatRuns(0);
        ball.setExtraRuns(0);
        ball.setExtraType("NONE");
        ball.setWicket(false);

        if (freeHit) {

            int[] runs = {0, 1, 2, 3, 4, 6};

            ball.setBatRuns(
                    runs[ThreadLocalRandom.current()
                            .nextInt(runs.length)]
            );

            return;
        }

        if (random < 5) {

            ball.setExtraType("WIDE");
            ball.setExtraRuns(1);

        } else if (random < 8) {

            ball.setExtraType("NO_BALL");
            ball.setExtraRuns(1);

        } else if (random < 13) {

            ball.setWicket(true);

        } else if (random < 38) {

            ball.setBatRuns(0);

        } else if (random < 68) {

            ball.setBatRuns(1);

        } else if (random < 80) {

            ball.setBatRuns(2);

        } else if (random < 82) {

            ball.setBatRuns(3);

        } else if (random < 94) {

            ball.setBatRuns(4);

        } else {

            ball.setBatRuns(6);
        }
    }

    private void updateScore(
            Innings innings,
            Ball ball) {

        innings.setRuns(
                innings.getRuns() + ball.getTotalRuns()
        );

        innings.setExtras(
                innings.getExtras() + ball.getExtraRuns()
        );

        if (ball.isLegal()) {

            innings.setLegalBalls(
                    innings.getLegalBalls() + 1
            );
        }

        if (ball.isWicket()) {

            innings.setWickets(
                    innings.getWickets() + 1
            );
        }
    }

    private Player[] determineBatters(
            List<Player> battingTeam,
            Innings innings,
            Ball previousBall) {

        if (previousBall == null) {

            return new Player[]{
                    battingTeam.get(0),
                    battingTeam.get(1)
            };
        }

        Player striker = previousBall.getBatter();

        Player nonStriker = previousBall.getNonStriker();

        if (previousBall.isWicket()) {

            striker = battingTeam.get(
                    innings.getWickets() + 1
            );
        }

        if (previousBall.getBatRuns() % 2 != 0) {

            Player temp = striker;

            striker = nonStriker;

            nonStriker = temp;
        }

        if (previousBall.isLegal()
                && innings.getLegalBalls() % 6 == 0) {

            Player temp = striker;

            striker = nonStriker;

            nonStriker = temp;
        }

        return new Player[]{striker, nonStriker};
    }

    private Player selectBowler(
            List<Player> bowlingTeam,
            int overNumber) {

        List<Player> bowlers = bowlingTeam.stream()
                .filter(player ->
                        "BOWLER".equals(player.getPlayerRole())
                                || "ALL_ROUNDER".equals(
                                player.getPlayerRole()
                        )
                )
                .toList();

        if (bowlers.isEmpty()) {

            throw new IllegalStateException(
                    "No bowlers available"
            );
        }

        int index = (overNumber - 1) % bowlers.size();

        return bowlers.get(index);
    }

    private boolean isInningsCompleted(
            CricketMatch match,
            Innings innings) {

        boolean allOut = innings.getWickets() >= 10;

        boolean oversCompleted =
                innings.getLegalBalls()
                        >= match.getTotalOvers() * 6;

        boolean targetReached =
                innings.getTarget() != null
                        && innings.getRuns() >= innings.getTarget();

        return allOut || oversCompleted || targetReached;
    }

    private void createSecondInnings(
            CricketMatch match,
            Innings firstInnings) {

        match.setCurrentInnings(2);

        Innings secondInnings = new Innings();

        secondInnings.setMatch(match);

        secondInnings.setMatchCycle(
                match.getMatchCycle()
        );

        secondInnings.setInningsNumber(2);

        secondInnings.setBattingTeam(
                firstInnings.getBowlingTeam()
        );

        secondInnings.setBowlingTeam(
                firstInnings.getBattingTeam()
        );

        secondInnings.setTarget(
                firstInnings.getRuns() + 1
        );

        secondInnings.setCompleted(false);

        inningsRepository.save(secondInnings);
    }

    private void restartMatch(CricketMatch match) {

        match.setMatchCycle(
                match.getMatchCycle() + 1
        );

        match.setCurrentInnings(1);
        match.setStatus("LIVE");

        Innings newInnings = new Innings();

        newInnings.setMatch(match);

        newInnings.setMatchCycle(
                match.getMatchCycle()
        );

        newInnings.setInningsNumber(1);

        newInnings.setBattingTeam(
                match.getTeamA()
        );

        newInnings.setBowlingTeam(
                match.getTeamB()
        );

        newInnings.setCompleted(false);

        inningsRepository.save(newInnings);
    }

    public record BallGenerated(
            Long ballId,
            BallResponse ball,
            boolean overCompleted,
            boolean inningsCompleted
    ) {}

    public java.util.Optional<String> currentBatters(
            String matchId, Innings innings) {

        if (innings.isCompleted()) {
            return java.util.Optional.empty();
        }

        List<Player> team = playerRepository
                .findByMatch_IdAndTeamNameOrderByBattingOrderAsc(
                        matchId,
                        innings.getBattingTeam()
                );

        if (team.size() < innings.getWickets() + 2) {
            return java.util.Optional.empty();
        }

        Ball last = ballRepository
                .findTopByMatch_IdOrderBySeqDesc(matchId)
                .filter(b -> innings.getId()
                        .equals(b.getInnings().getId()))
                .orElse(null);

        Player[] pair = determineBatters(team, innings, last);

        return java.util.Optional.of(
                "On strike: " + pair[0].getName()
                        + ". Non-striker: " + pair[1].getName() + "."
        );
    }
}