package com.krikbuzz.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PredictionRequest {

    @NotNull(message = "Innings is required")
    @Min(value = 1, message = "Invalid innings")
    @Max(value = 2, message = "Invalid innings")
    private Integer innings;

    @NotNull(message = "Over is required")
    @Min(value = 1, message = "Invalid over")
    private Integer over;

    @NotBlank(message = "Bucket is required")
    @Pattern(
            regexp = "^(0-5|6-10|11\\+)$",
            message = "Invalid prediction bucket"
    )
    private String bucket;
}