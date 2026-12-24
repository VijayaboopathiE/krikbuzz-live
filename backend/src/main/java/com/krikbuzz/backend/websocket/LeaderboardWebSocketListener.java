package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.dto.LeaderboardResponse;
import com.krikbuzz.backend.service.LeaderboardService;
import com.krikbuzz.backend.simulator.BallSimulator;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Component
@RequiredArgsConstructor
public class LeaderboardWebSocketListener {

    private final LeaderboardService leaderboardService;

    private final MatchWebSocketHandler webSocketHandler;

    private final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    @EventListener
    public void handleOverCompleted(
            BallSimulator.BallGenerated event) {

        BallResponse ball = event.ball();

        boolean matchCompleted =
                event.inningsCompleted()
                        && ball.getInnings() == 2;

        if (!event.overCompleted() && !matchCompleted) {
            return;
        }

        executor.execute(() -> {

            try {

                List<LeaderboardResponse> leaderboard;

                long matchCycle = ball.getMatchCycle();

                if (matchCompleted) {

                    leaderboard = List.of();

                    matchCycle++;

                } else {

                    leaderboard = leaderboardService
                            .getLeaderboard(ball.getMatchId());
                }

                Map<String, Object> message = Map.of(
                        "type", "leaderboard",
                        "matchId", ball.getMatchId(),
                        "matchCycle", matchCycle,
                        "leaderboard", leaderboard
                );

                webSocketHandler.broadcast(
                        ball.getMatchId(),
                        message
                );

            } catch (Exception exception) {

                log.error(
                        "Failed to broadcast leaderboard",
                        exception
                );
            }
        });
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }
}