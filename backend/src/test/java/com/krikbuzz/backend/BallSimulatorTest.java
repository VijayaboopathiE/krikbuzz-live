package com.krikbuzz.backend;

import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.entity.Player;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.simulator.BallSimulator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BallSimulatorTest {

    @Mock
    private InningsRepository inningsRepository;

    @InjectMocks
    private BallSimulator ballSimulator;

    @ParameterizedTest
    @CsvSource({
            "4, 0, NONE, false, 4, 1, 0",
            "6, 0, NONE, false, 6, 1, 0",
            "0, 1, WIDE, false, 1, 0, 0",
            "0, 1, NO_BALL, false, 1, 0, 0",
            "0, 0, NONE, true, 0, 1, 1"
    })
    void shouldUpdateScoreCorrectly(
            int batRuns,
            int extraRuns,
            String extraType,
            boolean wicket,
            int expectedRuns,
            int expectedLegalBalls,
            int expectedWickets) {

        Innings innings = new Innings();

        Ball ball = new Ball();

        ball.setBatRuns(batRuns);
        ball.setExtraRuns(extraRuns);
        ball.setExtraType(extraType);
        ball.setWicket(wicket);

        ReflectionTestUtils.invokeMethod(
                ballSimulator,
                "updateScore",
                innings,
                ball
        );

        assertEquals(expectedRuns, innings.getRuns());

        assertEquals(
                expectedLegalBalls,
                innings.getLegalBalls()
        );

        assertEquals(
                expectedWickets,
                innings.getWickets()
        );

        assertEquals(extraRuns, innings.getExtras());
    }

    @ParameterizedTest
    @CsvSource({
            "0, 1, false, 0",
            "1, 1, false, 1",
            "2, 2, false, 0",
            "0, 6, false, 1",
            "0, 1, true, 2"
    })
    void shouldRotateStrikeCorrectly(
            int runs,
            int legalBalls,
            boolean wicket,
            int expectedStrikerIndex) {

        Player rohit = new Player();
        rohit.setName("Rohit");

        Player gill = new Player();
        gill.setName("Gill");

        Player kohli = new Player();
        kohli.setName("Kohli");

        List<Player> team = List.of(
                rohit,
                gill,
                kohli
        );

        Innings innings = new Innings();

        innings.setLegalBalls(legalBalls);
        innings.setWickets(wicket ? 1 : 0);

        Ball previousBall = new Ball();

        previousBall.setBatter(rohit);
        previousBall.setNonStriker(gill);
        previousBall.setBatRuns(runs);
        previousBall.setExtraType("NONE");
        previousBall.setWicket(wicket);

        Player[] result = ReflectionTestUtils.invokeMethod(
                ballSimulator,
                "determineBatters",
                team,
                innings,
                previousBall
        );

        assertNotNull(result);

        assertSame(
                team.get(expectedStrikerIndex),
                result[0]
        );
    }

    @ParameterizedTest
    @CsvSource({
            "100, 5, 80, 150, false",
            "100, 10, 80, 150, true",
            "140, 5, 120, 150, true",
            "150, 5, 100, 150, true"
    })
    void shouldDetectInningsCompletion(
            int runs,
            int wickets,
            int legalBalls,
            int target,
            boolean expected) {

        CricketMatch match = new CricketMatch();

        match.setTotalOvers(20);

        Innings innings = new Innings();

        innings.setRuns(runs);
        innings.setWickets(wickets);
        innings.setLegalBalls(legalBalls);
        innings.setTarget(target);

        Boolean result = ReflectionTestUtils.invokeMethod(
                ballSimulator,
                "isInningsCompleted",
                match,
                innings
        );

        assertEquals(Boolean.valueOf(expected), result);
    }

    @Test
    void shouldCreateSecondInningsCorrectly() {

        CricketMatch match = new CricketMatch();

        match.setMatchCycle(1L);

        Innings firstInnings = new Innings();

        firstInnings.setRuns(180);
        firstInnings.setBattingTeam("India");
        firstInnings.setBowlingTeam("Australia");

        ReflectionTestUtils.invokeMethod(
                ballSimulator,
                "createSecondInnings",
                match,
                firstInnings
        );

        ArgumentCaptor<Innings> captor =
                ArgumentCaptor.forClass(Innings.class);

        verify(inningsRepository).save(captor.capture());

        Innings secondInnings = captor.getValue();

        assertEquals(2, match.getCurrentInnings());

        assertEquals(181, secondInnings.getTarget().intValue());

        assertEquals(
                "Australia",
                secondInnings.getBattingTeam()
        );

        assertEquals(
                "India",
                secondInnings.getBowlingTeam()
        );
    }

    @Test
    void shouldRestartMatchWithoutResettingSequence() {

        CricketMatch match = new CricketMatch();

        match.setTeamA("India");
        match.setTeamB("Australia");
        match.setMatchCycle(1L);
        match.setCurrentInnings(2);
        match.setLastSequence(250L);

        ReflectionTestUtils.invokeMethod(
                ballSimulator,
                "restartMatch",
                match
        );

        assertEquals(2L, match.getMatchCycle());

        assertEquals(1, match.getCurrentInnings());

        assertEquals(250L, match.getLastSequence());

        assertEquals("LIVE", match.getStatus());

        verify(inningsRepository).save(any(Innings.class));
    }
}