package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
public class CreateOrderResponse {

    private UUID orderId;
    private String status;
    private UUID warehouseId;
    private BigDecimal totalAmount;
    private String currency;
    private String paymentTransactionId;
    private Instant createdAt;
}
