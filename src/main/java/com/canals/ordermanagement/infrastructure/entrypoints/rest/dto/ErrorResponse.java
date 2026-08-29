package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(
    name = "ErrorResponse",
    description = "Error response",
    example = """
        {
          "error": "PAYMENT_FAILED",
          "message": "Payment was declined",
          "timestamp": "2026-08-22T12:00:00Z"
        }
    """
)
public class ErrorResponse {

    @Schema(
        description = "Error code",
        example = "PAYMENT_FAILED",
        allowableValues = {"PAYMENT_FAILED", "NO_WAREHOUSE_AVAILABLE", "INVALID_REQUEST"}
    )
    private String error;

    @Schema(
        description = "Error message",
        example = "Payment was declined"
    )
    private String message;

    @Schema(
        description = "Timestamp when error occurred"
    )
    private Instant timestamp;
}
