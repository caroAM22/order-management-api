package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * API response with OpenAPI documentation.
 * Equivalent to CreateOrderResponse but with schema annotations.
 */
@Data
@Builder
@Schema(
    name = "OrderResponse",
    description = "Successfully created order",
    example = """
        {
          "orderId": "550e8400-e29b-41d4-a716-446655440000",
          "status": "CONFIRMED",
          "warehouseId": "550e8400-e29b-41d4-a716-446655440002",
          "totalAmount": "1059.97",
          "currency": "USD",
          "paymentTransactionId": "txn_1234567890",
          "createdAt": "2026-08-22T12:00:00Z"
        }
    """
)
public class OrderResponse {

    @Schema(description = "Order ID")
    private UUID orderId;

    @Schema(description = "Order status", example = "CONFIRMED")
    private String status;

    @Schema(description = "Selected warehouse ID")
    private UUID warehouseId;

    @Schema(description = "Total order amount")
    private BigDecimal totalAmount;

    @Schema(description = "Currency code", example = "USD")
    private String currency;

    @Schema(description = "Payment transaction ID")
    private String paymentTransactionId;

    @Schema(description = "Order creation timestamp")
    private Instant createdAt;
}
