package com.krikbuzz.backend.controller;

import com.krikbuzz.backend.dto.AskRequest;
import com.krikbuzz.backend.dto.AskResponse;
import com.krikbuzz.backend.service.AskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/matches")
@RequiredArgsConstructor
public class AskController {

    private final AskService askService;

    @PostMapping("/{matchId}/ask")
    public AskResponse ask(
            @PathVariable("matchId") String matchId,
            @Valid @RequestBody AskRequest request) {

        return askService.ask(matchId, request);
    }
}