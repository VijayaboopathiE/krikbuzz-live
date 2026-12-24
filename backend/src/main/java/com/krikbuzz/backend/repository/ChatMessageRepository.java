package com.krikbuzz.backend.repository;

import com.krikbuzz.backend.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ChatMessageRepository
        extends JpaRepository<ChatMessage, Long> {

    List<ChatMessage> findTop50ByMatch_IdOrderByCreatedAtDesc(
            String matchId
    );

    long countByUser_IdAndMatch_IdAndCreatedAtAfter(
            Long userId,
            String matchId,
            Instant time
    );

    List<ChatMessage> findByMatch_IdAndIdGreaterThanOrderByIdAsc(
            String matchId,
            Long messageId
    );
}