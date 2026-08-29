package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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
public class CreateOrderResponse {

    private UUID orderId;
    private String status;
    private UUID warehouseId;
    private BigDecimal totalAmount;
    private String currency;
    private String paymentTransactionId;
    private Instant createdAt;
}
