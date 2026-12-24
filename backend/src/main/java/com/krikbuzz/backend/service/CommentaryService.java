package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.BallResponse;
import com.krikbuzz.backend.repository.BallRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommentaryService {

    private final AiService aiService;
    private final BallRepository ballRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Value("${gemini.commentary.enabled:true}")
    private boolean aiEnabled;

    private final Map<String, String> commentaryCache =
            new ConcurrentHashMap<>();

    private Instant nextAttempt = Instant.EPOCH;

    private final ThreadPoolExecutor executor =
            new ThreadPoolExecutor(
                    2,
                    4,
                    30,
                    TimeUnit.SECONDS,
                    new ArrayBlockingQueue<>(50)
            );

    public void generateCommentary(
            Long ballId,
            BallResponse ball) {

        try {

            executor.execute(() ->
                    processCommentary(ballId, ball)
            );

        } catch (RejectedExecutionException exception) {

            log.warn("Commentary queue is full");
        }
    }

    private void processCommentary(
            Long ballId,
            BallResponse ball) {

        String outcome = getOutcome(ball);

        String template = getTemplate(outcome);

        String commentary;

        if (template != null) {

            commentary = template
                    .replace("{batter}", ball.getBatter())
                    .replace("{bowler}", ball.getBowler());

        } else {

            commentary = fallbackCommentary(ball);
        }

        saveAndBroadcast(
                ballId,
                ball,
                commentary
        );
    }

    private String getOutcome(BallResponse ball) {

        if (ball.isWicket()) {
            return "WICKET";
        }

        if ("WIDE".equals(ball.getExtraType())) {
            return "WIDE";
        }

        if ("NO_BALL".equals(ball.getExtraType())) {
            return "NO_BALL";
        }

        return "RUNS_" + ball.getBatRuns();
    }

    private synchronized String getTemplate(String outcome) {

        String cached = commentaryCache.get(outcome);

        if (cached != null) {
            return cached;
        }

        if (!aiEnabled || Instant.now().isBefore(nextAttempt)) {
            return null;
        }

        String instruction = """
                You are a cricket commentator.

                Generate one short commentary template
                for the supplied delivery outcome.

                Use {batter} for the batsman.
                Use {bowler} for the bowler.

                Keep placeholders exactly as supplied.

                Do not invent player names, scores,
                shot directions or milestones.

                Use only the supplied outcome.
                No markdown or explanations.
                Maximum 20 words.
                """;

        String template = aiService
                .generate(instruction, outcome)
                .map(text -> text.replaceAll("\\s+", " "))
                .map(String::trim)
                .filter(text -> text.length() <= 200)
                .filter(text ->
                        text.contains("{batter}")
                                || text.contains("{bowler}")
                )
                .orElse(null);

        if (template == null) {

            nextAttempt = Instant.now()
                    .plusSeconds(1800);

            log.warn(
                    "AI commentary unavailable. Cooldown started."
            );

            return null;
        }

        commentaryCache.put(outcome, template);

        log.info("Commentary cached for {}", outcome);

        return template;
    }

    private String fallbackCommentary(BallResponse ball) {

        if (ball.isWicket()) {
            return "Wicket! " + ball.getBatter() + " is out.";
        }

        if ("WIDE".equals(ball.getExtraType())) {
            return "Wide delivery from "
                    + ball.getBowler() + ".";
        }

        if ("NO_BALL".equals(ball.getExtraType())) {
            return "No-ball from "
                    + ball.getBowler() + ".";
        }

        return switch (ball.getBatRuns()) {

            case 0 -> "Dot ball from "
                    + ball.getBowler() + ".";

            case 1 -> ball.getBatter()
                    + " takes a single.";

            case 2 -> ball.getBatter()
                    + " collects two runs.";

            case 3 -> ball.getBatter()
                    + " picks up three runs.";

            case 4 -> "Four runs for "
                    + ball.getBatter() + "!";

            case 6 -> "Six runs for "
                    + ball.getBatter() + "!";

            default -> ball.getBatter()
                    + " scores " + ball.getBatRuns() + " runs.";
        };
    }

    private void saveAndBroadcast(
            Long ballId,
            BallResponse ball,
            String commentary) {

        ballRepository.findById(ballId).ifPresent(entity -> {

            entity.setCommentary(commentary);

            ballRepository.save(entity);

            eventPublisher.publishEvent(
                    new CommentaryReady(
                            ball.getMatchId(),
                            ball.getSeq(),
                            commentary
                    )
            );
        });
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
    }

    public record CommentaryReady(
            String matchId,
            long seq,
            String commentary
    ) {}
}