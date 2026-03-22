package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;

import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(
        UUID customerId,
        String customerName,
        String creditCardNumber,
        ShippingAddress shippingAddress,
        List<ItemRequest> items) {

    public record ItemRequest(UUID productId, int quantity) {
    }
}
