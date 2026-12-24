package com.krikbuzz.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    private String type = "chat";

    private Long id;

    private String matchId;

    private Long userId;

    private String name;

    private String text;

    private Instant createdAt;
}