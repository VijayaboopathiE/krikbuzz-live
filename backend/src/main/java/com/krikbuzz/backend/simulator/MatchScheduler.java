package com.krikbuzz.backend.simulator;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class MatchScheduler {

    private final BallSimulator ballSimulator;

    private volatile boolean applicationReady = false;

    @EventListener(ApplicationReadyEvent.class)
    public void startSimulator() {

        applicationReady = true;

        log.info("Cricket match simulator started");
    }

    @Scheduled(fixedRate = 2000)
    public void generateNextBall() {

        if (!applicationReady) {
            return;
        }

        try {

            ballSimulator.simulateBall("demo");

        } catch (Exception exception) {

            log.error(
                    "Failed to generate delivery",
                    exception
            );
        }
    }
}