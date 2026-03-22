package com.canals.ordermanagement.domain.model.order;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class OrderTest {

    @Test
    void shouldCreateOrderWithBuilder() {
        Money totalAmount = new Money(new BigDecimal("2029.97"), "USD");

        Order order = Order.builder()
                .id(UUID.randomUUID())
                .customerId(UUID.randomUUID())
                .customerName("Jane Doe")
                .shippingAddress(new ShippingAddress("123 Main", "NYC", "US", "10001"))
                .warehouseId(UUID.randomUUID())
                .totalAmount(totalAmount)
                .paymentTransactionId("txn_123")
                .status(OrderStatus.CONFIRMED)
                .createdAt(Instant.now())
                .build();

        assertNotNull(order.getId());
        assertNotNull(order.getCreatedAt());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(new BigDecimal("2029.97"), order.getTotalAmount().amount());
        assertEquals("USD", order.getTotalAmount().currency());
    }

    @Test
    void shouldStoreAllFields() {
        UUID customerId = UUID.randomUUID();
        UUID warehouseId = UUID.randomUUID();

        Order order = Order.builder()
                .id(UUID.randomUUID())
                .customerId(customerId)
                .customerName("John")
                .shippingAddress(new ShippingAddress("456 Oak", "LA", "US", "90001"))
                .warehouseId(warehouseId)
                .totalAmount(new Money(new BigDecimal("149.97"), "USD"))
                .paymentTransactionId("txn_456")
                .status(OrderStatus.CONFIRMED)
                .createdAt(Instant.now())
                .build();

        assertEquals(customerId, order.getCustomerId());
        assertEquals(warehouseId, order.getWarehouseId());
        assertEquals("txn_456", order.getPaymentTransactionId());
    }
}
