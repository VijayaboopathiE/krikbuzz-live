package com.krikbuzz.backend;

import com.krikbuzz.backend.dto.ChatRequest;
import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.entity.ChatMessage;
import com.krikbuzz.backend.entity.CricketMatch;
import com.krikbuzz.backend.entity.User;
import com.krikbuzz.backend.repository.ChatMessageRepository;
import com.krikbuzz.backend.repository.UserRepository;
import com.krikbuzz.backend.service.ChatService;
import com.krikbuzz.backend.service.MatchService;
import com.krikbuzz.backend.service.ModerationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatMessageRepository chatMessageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private MatchService matchService;

    @Mock
    private ModerationService moderationService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ChatService chatService;

    private ChatRequest request;

    @BeforeEach
    void setup() {

        CricketMatch match = new CricketMatch();
        match.setId("demo");

        User user = new User(
                "Vijay",
                "vijay@example.com",
                "testPasswordHash"
        );

        request = new ChatRequest();
        request.setText("India will win!");

        when(matchService.getMatchById("demo"))
                .thenReturn(match);

        when(userRepository.findById(7L))
                .thenReturn(Optional.of(user));
    }

    @Test
    void shouldSaveValidMessage() {

        mockSave();

        ChatResponse response = chatService.sendMessage(
                "demo", 7L, request
        );

        assertNotNull(response);

        assertEquals("Vijay", response.getName());

        assertEquals("India will win!", response.getText());

        assertEquals("chat", response.getType());

        verify(moderationService)
                .validateMessage("India will win!");

        verify(chatMessageRepository)
                .save(any(ChatMessage.class));

        verify(eventPublisher)
                .publishEvent(
                        any(ChatService.ChatMessageCreated.class)
                );
    }

    @Test
    void shouldRejectAbusiveMessage() {

        request.setText("Blocked test message");

        doThrow(new ResponseStatusException(
                HttpStatusCode.valueOf(422),
                "Message violates community guidelines"
        )).when(moderationService)
                .validateMessage("Blocked test message");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo", 7L, request
                )
        );

        assertEquals(422, exception.getStatusCode().value());

        verifyNoInteractions(chatMessageRepository);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void shouldAllowFiveMessages() {

        mockSave();

        for (int i = 0; i < 5; i++) {

            chatService.sendMessage(
                    "demo", 7L, request
            );
        }

        verify(chatMessageRepository, times(5))
                .save(any(ChatMessage.class));
    }

    @Test
    void shouldRejectSixthMessage() {

        mockSave();

        for (int i = 0; i < 5; i++) {

            chatService.sendMessage(
                    "demo", 7L, request
            );
        }

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo", 7L, request
                )
        );

        assertEquals(429, exception.getStatusCode().value());

        verify(chatMessageRepository, times(5))
                .save(any(ChatMessage.class));

        verify(moderationService, times(5))
                .validateMessage(anyString());
    }

    @Test
    void shouldRejectWhenModerationUnavailable() {

        doThrow(new ResponseStatusException(
                HttpStatusCode.valueOf(503),
                "Moderation unavailable"
        )).when(moderationService)
                .validateMessage(anyString());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> chatService.sendMessage(
                        "demo", 7L, request
                )
        );

        assertEquals(503, exception.getStatusCode().value());

        verifyNoInteractions(chatMessageRepository);

        verifyNoInteractions(eventPublisher);
    }

    private void mockSave() {

        when(chatMessageRepository.save(
                any(ChatMessage.class)
        )).thenAnswer(invocation -> {

            ChatMessage message = invocation.getArgument(0);

            message.setId(1L);

            return message;
        });
    }
}