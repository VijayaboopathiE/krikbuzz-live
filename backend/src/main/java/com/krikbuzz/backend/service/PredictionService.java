package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.dto.PredictionResponse;
import com.krikbuzz.backend.entity.*;
import com.krikbuzz.backend.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PredictionService {

    private final PredictionRepository predictionRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    @Transactional
    public PredictionResponse createPrediction(
            String matchId,
            Long userId,
            PredictionRequest request) {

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

        if (request.getInnings() != match.getCurrentInnings()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid innings"
            );
        }

        Innings innings = inningsRepository
                .findByMatch_IdAndMatchCycleAndInningsNumber(
                        matchId,
                        match.getMatchCycle(),
                        request.getInnings()
                )
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Innings not found"
                ));

        if (innings.isCompleted()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Innings already completed"
            );
        }

        int currentOver = innings.getLegalBalls() / 6 + 1;

        boolean overStarted = ballRepository
                .existsByInnings_IdAndOverNumber(
                        innings.getId(),
                        currentOver
                );

        int allowedOver = overStarted
                ? currentOver + 1
                : currentOver;

        if (request.getOver() > match.getTotalOvers()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Over exceeds match limit"
            );
        }

        if (request.getOver() != allowedOver) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Prediction is locked or over is invalid"
            );
        }

        boolean alreadyPredicted = predictionRepository
                .existsByUser_IdAndInnings_IdAndOverNumber(
                        userId,
                        innings.getId(),
                        request.getOver()
                );

        if (alreadyPredicted) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You have already predicted this over"
            );
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        Prediction prediction = new Prediction();

        prediction.setUser(user);
        prediction.setInnings(innings);
        prediction.setOverNumber(request.getOver());
        prediction.setBucket(request.getBucket());

        Prediction savedPrediction =
                predictionRepository.save(prediction);

        return new PredictionResponse(
                savedPrediction.getId(),
                matchId,
                innings.getInningsNumber(),
                savedPrediction.getOverNumber(),
                savedPrediction.getBucket(),
                savedPrediction.getPoints(),
                savedPrediction.getCreatedAt()
        );
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void scoreOver(Innings innings, int overNumber) {

        List<Ball> balls = ballRepository
                .findByInnings_IdAndOverNumberOrderBySeqAsc(
                        innings.getId(),
                        overNumber
                );

        long legalBalls = balls.stream()
                .filter(Ball::isLegal)
                .count();

        if (legalBalls < 6) {
            return;
        }

        int totalRuns = balls.stream()
                .mapToInt(Ball::getTotalRuns)
                .sum();

        String actualBucket = getBucket(totalRuns);

        List<Prediction> predictions = predictionRepository
                .findByInnings_IdAndOverNumberAndPointsIsNull(
                        innings.getId(),
                        overNumber
                );

        for (Prediction prediction : predictions) {

            int points = calculatePoints(
                    prediction.getBucket(),
                    actualBucket
            );

            prediction.setPoints(points);
        }

        predictionRepository.saveAll(predictions);
    }

    private String getBucket(int runs) {

        if (runs <= 5) {
            return "0-5";
        }

        if (runs <= 10) {
            return "6-10";
        }

        return "11+";
    }

    private int calculatePoints(
            String predictedBucket,
            String actualBucket) {

        int predictedIndex = getBucketIndex(predictedBucket);
        int actualIndex = getBucketIndex(actualBucket);

        int difference = Math.abs(
                predictedIndex - actualIndex
        );

        return switch (difference) {
            case 0 -> 10;
            case 1 -> 3;
            default -> 0;
        };
    }

    private int getBucketIndex(String bucket) {

        return switch (bucket) {
            case "0-5" -> 0;
            case "6-10" -> 1;
            case "11+" -> 2;
            default -> throw new IllegalArgumentException(
                    "Invalid bucket"
            );
        };
    }
}