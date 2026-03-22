package com.canals.ordermanagement.domain.model.order;

import com.canals.ordermanagement.domain.model.common.Money;

import java.util.UUID;

public record OrderItem(
        UUID productId,
        String productName,
        int quantity,
        Money unitPrice) {

    public Money totalPrice() {
        return unitPrice.multiply(quantity);
    }
}
