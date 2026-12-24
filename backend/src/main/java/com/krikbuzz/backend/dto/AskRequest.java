package com.krikbuzz.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AskRequest {

    @NotBlank(message = "Question cannot be empty")
    @Size(max = 500, message = "Question must not exceed 500 characters")
    private String question;
}