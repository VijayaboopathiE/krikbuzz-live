package com.krikbuzz.backend.service;

import com.krikbuzz.backend.dto.ChatRequest;
import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final UserRepository userRepository;
    private final MatchService matchService;
    private final ModerationService moderationService;
    private final ApplicationEventPublisher eventPublisher;

    private final Map<Long, Deque<Long>> messageHistory =
            new HashMap<>();

    private static final int MAX_MESSAGES = 5;

    private static final long TIME_WINDOW = 10_000L;

    private long lastCleanup = 0;

    public ChatResponse sendMessage(
            String matchId,
            Long userId,
            ChatRequest request) {

        CricketMatch match = matchService.getMatchById(matchId);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "User not found"
                ));

        String text = request.getText().trim();

        checkRateLimit(userId);

        moderationService.validateMessage(text);

        ChatMessage message = new ChatMessage();

        message.setUser(user);
        message.setMatch(match);
        message.setText(text);

        ChatMessage savedMessage =
                chatMessageRepository.save(message);

        ChatResponse response = toChatResponse(savedMessage);

        eventPublisher.publishEvent(
                new ChatMessageCreated(response)
        );

        return response;
    }

    @Transactional(readOnly = true)
    public List<ChatResponse> getRecentMessages(String matchId) {

        matchService.getMatchById(matchId);

        List<ChatMessage> messages = new ArrayList<>(
                chatMessageRepository
                        .findTop50ByMatch_IdOrderByCreatedAtDesc(
                                matchId
                        )
        );

        Collections.reverse(messages);

        return messages.stream()
                .map(this::toChatResponse)
                .toList();
    }

    private synchronized void checkRateLimit(Long userId) {

        long now = System.currentTimeMillis();

        if (now - lastCleanup >= TIME_WINDOW) {

            messageHistory.entrySet().removeIf(entry ->
                    entry.getValue().isEmpty()
                            || now - entry.getValue().peekLast()
                            >= TIME_WINDOW
            );

            lastCleanup = now;
        }

        Deque<Long> timestamps = messageHistory
                .computeIfAbsent(
                        userId,
                        key -> new ArrayDeque<>()
                );

        while (!timestamps.isEmpty()
                && now - timestamps.peekFirst() >= TIME_WINDOW) {

            timestamps.removeFirst();
        }

        if (timestamps.size() >= MAX_MESSAGES) {

            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Maximum 5 messages allowed per 10 seconds"
            );
        }

        timestamps.addLast(now);
    }

    private ChatResponse toChatResponse(ChatMessage message) {

        return new ChatResponse(
                "chat",
                message.getId(),
                message.getMatch().getId(),
                message.getUser().getId(),
                message.getUser().getName(),
                message.getText(),
                message.getCreatedAt()
        );
    }

    public record ChatMessageCreated(ChatResponse message) {}
}