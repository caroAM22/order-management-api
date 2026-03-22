package com.canals.ordermanagement.domain.model.order;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class Order {

    private final UUID id;
    private final UUID customerId;
    private final String customerName;
    private final ShippingAddress shippingAddress;
    private final UUID warehouseId;
    private final Money totalAmount;
    private final String paymentTransactionId;
    private final OrderStatus status;
    private final Instant createdAt;
}
