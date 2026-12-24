package com.krikbuzz.backend.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AiService {

    private final RestClient restClient;

    private final String model;

    public AiService(
            @Value("${gemini.api-key}") String apiKey,
            @Value("${gemini.model}") String model) {

        this.model = model;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(3000);
        factory.setReadTimeout(8000);

        this.restClient = RestClient.builder()
                .baseUrl(
                        "https://generativelanguage.googleapis.com/v1beta"
                )
                .defaultHeader("x-goog-api-key", apiKey)
                .requestFactory(factory)
                .build();
    }

    public Optional<String> generate(
            String instruction,
            String input) {

        Map<String, Object> requestBody = Map.of(
                "systemInstruction", Map.of(
                        "parts", List.of(
                                Map.of("text", instruction)
                        )
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(
                                        Map.of("text", input)
                                )
                        )
                ),
                "generationConfig", Map.of(
                        "temperature", 0.1,
                        "maxOutputTokens", 512
                )
        );

        try {

            GeminiResponse response = restClient.post()
                    .uri("/models/{model}:generateContent", model)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(requestBody)
                    .retrieve()
                    .body(GeminiResponse.class);

            if (response == null
                    || response.candidates() == null
                    || response.candidates().isEmpty()) {

                return Optional.empty();
            }

            Candidate candidate = response.candidates().get(0);

            if (candidate.content() == null
                    || candidate.content().parts() == null) {

                return Optional.empty();
            }

            return candidate.content().parts()
                    .stream()
                    .filter(part -> !Boolean.TRUE.equals(part.thought()))
                    .map(Part::text)
                    .filter(text -> text != null && !text.isBlank())
                    .map(String::trim)
                    .findFirst();

        }  catch (org.springframework.web.client.RestClientResponseException exception) {

        System.err.println(
                "Gemini HTTP Error: " + exception.getStatusCode()
        );

        return Optional.empty();

    } catch (RestClientException exception) {

        System.err.println(
                "Gemini Connection Error: "
                        + exception.getClass().getSimpleName()
        );

        return Optional.empty();
    }
    }

    private record GeminiResponse(
            List<Candidate> candidates
    ) {}

    private record Candidate(
            Content content
    ) {}

    private record Content(
            List<Part> parts
    ) {}

    private record Part(
            String text,
            Boolean thought
    ) {}
}
