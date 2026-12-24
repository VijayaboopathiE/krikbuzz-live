package com.krikbuzz.backend.websocket;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.entity.Ball;
import com.krikbuzz.backend.service.BallService;
import com.krikbuzz.backend.service.ChatService;
import com.krikbuzz.backend.service.CommentaryService;
import com.krikbuzz.backend.service.MatchService;
import com.krikbuzz.backend.simulator.BallSimulator;
import jakarta.annotation.PreDestroy;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.*;

@Slf4j
@Component
@RequiredArgsConstructor
public class MatchWebSocketHandler
        extends TextWebSocketHandler {

    private final BallService ballService;
    private final MatchService matchService;
    private final JsonMapper jsonMapper;
    private final EntityManager entityManager;
    private final TransactionTemplate transactionTemplate;

    private final Map<String, Client> clients =
            new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session) throws Exception {

        try {

            var params = UriComponentsBuilder
                    .fromUri(Objects.requireNonNull(session.getUri()))
                    .build()
                    .getQueryParams();

            String matchId = params.getFirst("matchId");

            String sinceValue = params.getFirst("since");

            long since = sinceValue == null
                    ? 0L
                    : Long.parseLong(sinceValue);

            if (matchId == null
                    || matchId.isBlank()
                    || since < 0) {

                session.close(CloseStatus.POLICY_VIOLATION);
                return;
            }

            Client client = new Client(
                    session,
                    matchId,
                    since
            );

            client.enqueue(() -> {

                clients.put(session.getId(), client);

                if (!session.isOpen()) {
                    disconnect(client);
                    return;
                }

                long latestSequence = matchService
                        .getMatchById(matchId)
                        .getLastSequence();

                if (since > latestSequence) {
                    disconnect(client);
                    return;
                }

                replayMissedBalls(client, latestSequence);

                log.info(
                        "WebSocket connected: {}",
                        session.getId()
                );
            });

        } catch (IllegalArgumentException exception) {

            session.close(CloseStatus.POLICY_VIOLATION);
        }
    }

    private void replayMissedBalls(
            Client client,
            long latestSequence) {

        while (client.lastSequence < latestSequence
                && client.session.isOpen()) {

            List<BallResponse> missedBalls =
                    loadReplayPage(
                            client.matchId,
                            client.lastSequence,
                            latestSequence
                    );

            if (missedBalls.isEmpty()) {
                throw new IllegalStateException(
                        "Missing ball sequence"
                );
            }

            for (BallResponse ball : missedBalls) {

                client.sendBall(
                        ball.getSeq(),
                        jsonMapper.writeValueAsString(ball)
                );
            }
        }
    }

    private List<BallResponse> loadReplayPage(
            String matchId,
            long since,
            long latestSequence) {

        return Objects.requireNonNull(
                transactionTemplate.execute(status -> {

                    String query = """
                            SELECT b FROM Ball b
                            JOIN FETCH b.match
                            JOIN FETCH b.innings
                            JOIN FETCH b.batter
                            JOIN FETCH b.nonStriker
                            JOIN FETCH b.bowler
                            WHERE b.match.id = :matchId
                            AND b.seq > :since
                            AND b.seq <= :latest
                            ORDER BY b.seq ASC
                            """;

                    return entityManager
                            .createQuery(query, Ball.class)
                            .setParameter("matchId", matchId)
                            .setParameter("since", since)
                            .setParameter("latest", latestSequence)
                            .setMaxResults(200)
                            .getResultList()
                            .stream()
                            .map(ballService::toBallResponse)
                            .toList();
                })
        );
    }

    @EventListener
    public void handleBallGenerated(
            BallSimulator.BallGenerated event) {

        BallResponse ball = event.ball();

        String json = jsonMapper.writeValueAsString(ball);

        for (Client client : clients.values()) {

            if (client.matchId.equals(ball.getMatchId())) {

                client.enqueue(() ->
                        client.sendBall(ball.getSeq(), json)
                );
            }
        }
    }

    @EventListener
    public void handleChatMessage(
            ChatService.ChatMessageCreated event) {

        broadcast(
                event.message().getMatchId(),
                event.message()
        );
    }

    @EventListener
    public void handleCommentary(
            CommentaryService.CommentaryReady event) {

        Map<String, Object> message = Map.of(
                "type", "commentary",
                "matchId", event.matchId(),
                "seq", event.seq(),
                "commentary", event.commentary()
        );

        broadcast(event.matchId(), message);
    }

    public void broadcast(
            String matchId,
            Object message) {

        String json = jsonMapper.writeValueAsString(message);

        for (Client client : clients.values()) {

            if (client.matchId.equals(matchId)) {

                client.enqueue(() -> client.send(json));
            }
        }
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status) {

        Client client = clients.remove(session.getId());

        if (client != null) {
            client.writer.shutdownNow();
        }

        log.info(
                "WebSocket disconnected: {}",
                session.getId()
        );
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception) throws Exception {

        Client client = clients.get(session.getId());

        if (client != null) {
            disconnect(client);
        } else if (session.isOpen()) {
            session.close(CloseStatus.SERVER_ERROR);
        }
    }

    private void disconnect(Client client) {

        clients.remove(client.session.getId(), client);

        client.writer.shutdownNow();

        try {

            if (client.session.isOpen()) {
                client.session.close();
            }

        } catch (IOException exception) {

            log.warn("WebSocket close failed", exception);
        }
    }

    @PreDestroy
    public void shutdown() {

        clients.values().forEach(this::disconnect);

        clients.clear();
    }

    private final class Client {

        private final WebSocketSession session;

        private final String matchId;

        private long lastSequence;

        private final ThreadPoolExecutor writer =
                new ThreadPoolExecutor(
                        0,
                        1,
                        30,
                        TimeUnit.SECONDS,
                        new ArrayBlockingQueue<>(512)
                );

        private Client(
                WebSocketSession session,
                String matchId,
                long lastSequence) {

            this.session = session;
            this.matchId = matchId;
            this.lastSequence = lastSequence;
        }

        private void enqueue(Runnable task) {

            try {

                writer.execute(() -> {

                    try {

                        task.run();

                    } catch (Exception exception) {

                        log.warn(
                                "WebSocket delivery failed: {}",
                                session.getId(),
                                exception
                        );

                        disconnect(this);
                    }
                });

            } catch (RejectedExecutionException exception) {

                if (!writer.isShutdown()) {
                    CompletableFuture.runAsync(
                            () -> disconnect(this)
                    );
                }
            }
        }

        private void sendBall(long seq, String json) {

            if (seq <= lastSequence) {
                return;
            }

            if (seq != lastSequence + 1) {
                throw new IllegalStateException(
                        "Ball sequence gap detected"
                );
            }

            send(json);

            lastSequence = seq;
        }

        private void send(String json) {

            try {

                if (session.isOpen()) {

                    session.sendMessage(
                            new TextMessage(json)
                    );

                } else {

                    disconnect(this);
                }

            } catch (IOException exception) {

                throw new IllegalStateException(
                        "Unable to send WebSocket message",
                        exception
                );
            }
        }
    }
}