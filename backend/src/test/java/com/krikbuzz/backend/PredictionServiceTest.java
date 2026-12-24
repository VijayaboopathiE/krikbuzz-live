package com.krikbuzz.backend;

import com.krikbuzz.backend.dto.PredictionRequest;
import com.krikbuzz.backend.entity.*;
import com.krikbuzz.backend.repository.*;
import com.krikbuzz.backend.service.PredictionService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PredictionServiceTest {

    @Mock
    private PredictionRepository predictionRepository;

    @Mock
    private InningsRepository inningsRepository;

    @Mock
    private BallRepository ballRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private PredictionService predictionService;

    @ParameterizedTest
    @CsvSource({
            "0-5, 5, 10",
            "6-10, 6, 10",
            "6-10, 10, 10",
            "11+, 11, 10",
            "0-5, 8, 3",
            "11+, 8, 3",
            "0-5, 12, 0",
            "11+, 4, 0"
    })
    void shouldCalculatePointsCorrectly(
            String bucket,
            int runs,
            int expectedPoints) {

        Innings innings = new Innings();
        innings.setId(1L);

        Prediction prediction = new Prediction();
        prediction.setBucket(bucket);

        List<Ball> balls = createOver(runs);

        when(ballRepository
                .findByInnings_IdAndOverNumberOrderBySeqAsc(
                        1L, 1
                ))
                .thenReturn(balls);

        when(predictionRepository
                .findByInnings_IdAndOverNumberAndPointsIsNull(
                        1L, 1
                ))
                .thenReturn(List.of(prediction));

        predictionService.scoreOver(innings, 1);

        assertEquals(
                expectedPoints,
                prediction.getPoints().intValue()
        );
    }

    @Test
    void shouldRejectDuplicatePrediction() {

        setupMatch();

        PredictionRequest request = new PredictionRequest();

        request.setInnings(1);
        request.setOver(1);
        request.setBucket("6-10");

        when(predictionRepository
                .existsByUser_IdAndInnings_IdAndOverNumber(
                        7L, 1L, 1
                ))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> predictionService.createPrediction(
                        "demo", 7L, request
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        assertEquals(
                "You have already predicted this over",
                exception.getReason()
        );

        verify(predictionRepository, never())
                .save(any(Prediction.class));
    }

    @Test
    void shouldLockPredictionAfterOverStarts() {

        setupMatch();

        PredictionRequest request = new PredictionRequest();

        request.setInnings(1);
        request.setOver(1);
        request.setBucket("0-5");

        when(ballRepository
                .existsByInnings_IdAndOverNumber(1L, 1))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> predictionService.createPrediction(
                        "demo", 7L, request
                )
        );

        assertEquals(409, exception.getStatusCode().value());

        verify(predictionRepository, never())
                .save(any(Prediction.class));
    }

    @Test
    void shouldNotScoreIncompleteOver() {

        Innings innings = new Innings();
        innings.setId(1L);

        List<Ball> balls = createOver(6);

        balls.remove(5);

        when(ballRepository
                .findByInnings_IdAndOverNumberOrderBySeqAsc(
                        1L, 1
                ))
                .thenReturn(balls);

        predictionService.scoreOver(innings, 1);

        verifyNoInteractions(predictionRepository);
    }

    private void setupMatch() {

        CricketMatch match = new CricketMatch();

        match.setId("demo");
        match.setStatus("LIVE");
        match.setCurrentInnings(1);
        match.setMatchCycle(1L);
        match.setTotalOvers(20);

        Innings innings = new Innings();

        innings.setId(1L);
        innings.setInningsNumber(1);
        innings.setLegalBalls(0);
        innings.setCompleted(false);

        when(entityManager.find(
                CricketMatch.class,
                "demo",
                LockModeType.PESSIMISTIC_WRITE
        )).thenReturn(match);

        when(inningsRepository
                .findByMatch_IdAndMatchCycleAndInningsNumber(
                        "demo", 1L, 1
                ))
                .thenReturn(Optional.of(innings));
    }

    private List<Ball> createOver(int totalRuns) {

        List<Ball> balls = new ArrayList<>();

        int remainingRuns = totalRuns;

        for (int i = 0; i < 6; i++) {

            Ball ball = new Ball();

            int runs = Math.min(remainingRuns, 2);

            ball.setBatRuns(runs);
            ball.setExtraType("NONE");
            ball.setExtraRuns(0);

            remainingRuns -= runs;

            balls.add(ball);
        }

        return balls;
    }
}