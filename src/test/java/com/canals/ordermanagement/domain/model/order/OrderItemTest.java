package com.canals.ordermanagement.domain.model.order;

import com.canals.ordermanagement.domain.model.common.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrderItemTest {

    @Test
    void shouldCalculateTotalPrice() {
        OrderItem item = new OrderItem(
                UUID.randomUUID(), "Laptop", 3,
                new Money(new BigDecimal("100.00"), "USD"));

        Money total = item.totalPrice();

        assertEquals(new BigDecimal("300.00"), total.amount());
        assertEquals("USD", total.currency());
    }

    @Test
    void shouldCalculateTotalForSingleQuantity() {
        OrderItem item = new OrderItem(
                UUID.randomUUID(), "Mouse", 1,
                new Money(new BigDecimal("29.99"), "USD"));

        assertEquals(new BigDecimal("29.99"), item.totalPrice().amount());
    }
}
