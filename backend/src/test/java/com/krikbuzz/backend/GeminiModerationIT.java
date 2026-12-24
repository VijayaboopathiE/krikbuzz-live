package com.krikbuzz.backend;

import com.krikbuzz.backend.service.AiService;
import com.krikbuzz.backend.service.ModerationService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GeminiModerationIT {

    @Test
    void testGeminiModeration() {

        String apiKey = System.getenv("GEMINI_API_KEY");

        assertNotNull(
                apiKey,
                "GEMINI_API_KEY is missing"
        );

        AiService aiService = new AiService(
                apiKey,
                "gemini-3.1-flash-lite"
        );

        ModerationService moderationService =
                new ModerationService(aiService);

        assertDoesNotThrow(() ->
                moderationService.validateMessage(
                        "India will win this match!"
                )
        );

        System.out.println("Gemini moderation test passed");
    }
}