package com.krikbuzz.backend;

import com.krikbuzz.backend.dto.AskRequest;
import com.krikbuzz.backend.dto.AskResponse;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.Innings;
import com.krikbuzz.backend.repository.InningsRepository;
import com.krikbuzz.backend.service.AiService;
import com.krikbuzz.backend.service.AskService;
import com.krikbuzz.backend.service.MatchService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.krikbuzz.backend.simulator.BallSimulator;

@ExtendWith(MockitoExtension.class)
class AskServiceTest {

    @Mock
    private AiService aiService;

    @Mock
    private MatchService matchService;

    @Mock
    private InningsRepository inningsRepository;

    @Mock
    private EntityManager entityManager;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock(answer = Answers.RETURNS_SELF)
    private TypedQuery<Object[]> query;

    @Mock
    private BallSimulator ballSimulator;

    @InjectMocks
    private AskService askService;

    private static final String UNKNOWN =
            "I cannot answer this using the available match data.";

    @BeforeEach
    void setup() {

        CricketMatch match = new CricketMatch();

        match.setId("demo");
        match.setTeamA("India");
        match.setTeamB("Australia");
        match.setMatchCycle(1L);
        match.setCurrentInnings(1);
        match.setMatchType("T20");
        match.setVenue("Chennai");

        Innings innings = new Innings();

        innings.setRuns(120);
        innings.setWickets(3);
        innings.setLegalBalls(90);
        innings.setExtras(5);
        innings.setBattingTeam("India");
        innings.setBowlingTeam("Australia");

        when(transactionManager.getTransaction(
                any(TransactionDefinition.class)
        )).thenReturn(new SimpleTransactionStatus());

        when(matchService.getMatchById("demo"))
                .thenReturn(match);

        when(inningsRepository
                .findByMatch_IdAndMatchCycleAndInningsNumber(
                        "demo", 1L, 1
                ))
                .thenReturn(Optional.of(innings));

        when(entityManager.createQuery(
                anyString(),
                eq(Object[].class)
        )).thenReturn(query);

        when(query.getResultList()).thenReturn(
                List.<Object[]>of(
                        new Object[]{"Virat Kohli", 72L},
                        new Object[]{"Rohit Sharma", 40L}
                )
        );
    }

    @Test
    void shouldReturnCorrectScore() {

        mockAi("SCORE");

        AskResponse response = ask(
                "What is the current score?"
        );

        assertEquals(
                "India are 120/3 in 15.0 overs.",
                response.getAnswer()
        );
    }

    @Test
    void shouldReturnTopScorer() {

        mockAi("TOP_SCORER");

        AskResponse response = ask(
                "Who is the top scorer?"
        );

        assertEquals(
                "Top scorer(s): Virat Kohli with 72 runs.",
                response.getAnswer()
        );
    }

    @Test
    void shouldReturnCorrectRunRate() {

        mockAi("RUN_RATE");

        AskResponse response = ask(
                "What is the run rate?"
        );

        assertEquals(
                "The current run rate is 8.0.",
                response.getAnswer()
        );
    }

    @Test
    void shouldRejectUnknownQuestion() {

        mockAi("UNKNOWN");

        AskResponse response = ask(
                "Who will win tomorrow?"
        );

        assertEquals(UNKNOWN, response.getAnswer());
    }

    @Test
    void shouldRejectInventedStatistics() {

        mockAi("Virat Kohli scored 999 runs");

        AskResponse response = ask(
                "Who is the top scorer?"
        );

        assertEquals(UNKNOWN, response.getAnswer());

        assertFalse(
                response.getAnswer().contains("999")
        );
    }

    @Test
    void shouldHandleAiUnavailable() {

        when(aiService.generate(
                anyString(),
                anyString()
        )).thenReturn(Optional.empty());

        AskResponse response = ask(
                "What is the score?"
        );

        assertEquals(
                "India are 120/3 in 15.0 overs.",
                response.getAnswer()
        );
    }

    @Test
    void shouldRejectUnavailableTarget() {

        mockAi("TARGET");

        AskResponse response = ask(
                "What is the target?"
        );

        assertEquals(UNKNOWN, response.getAnswer());
    }

    private void mockAi(String result) {

        when(aiService.generate(
                anyString(),
                anyString()
        )).thenReturn(Optional.of(result));
    }

    private AskResponse ask(String question) {

        AskRequest request = new AskRequest();

        request.setQuestion(question);

        return askService.ask("demo", request);
    }
}