package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.ChatRequest;
import com.krikbuzz.backend.dto.ChatResponse;
import com.krikbuzz.backend.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/{matchId}/chat")
    public ChatResponse sendMessage(
            @PathVariable("matchId") String matchId,
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ChatRequest request) {

        Long userId = Long.parseLong(jwt.getSubject());

        return chatService.sendMessage(
                matchId,
                userId,
                request
        );
    }

    @GetMapping("/{matchId}/chat")
    public List<ChatResponse> getRecentMessages(
            @PathVariable("matchId") String matchId) {

        return chatService.getRecentMessages(matchId);
    }
}