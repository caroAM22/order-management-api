package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderItem;
import com.canals.ordermanagement.domain.model.order.OrderStatus;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.entities.OrderEntity;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.entities.OrderItemEntity;

import java.util.UUID;

public class OrderEntityMapper {

    public OrderEntity toEntity(Order order) {
        return OrderEntity.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .customerName(order.getCustomerName())
                .shippingStreet(order.getShippingAddress().street())
                .shippingCity(order.getShippingAddress().city())
                .shippingCountry(order.getShippingAddress().country())
                .shippingZip(order.getShippingAddress().zip())
                .warehouseId(order.getWarehouseId())
                .totalAmount(order.getTotalAmount().amount())
                .currency(order.getTotalAmount().currency())
                .paymentTxId(order.getPaymentTransactionId())
                .status(order.getStatus().name())
                .createdAt(order.getCreatedAt())
                .build();
    }

    public OrderItemEntity toItemEntity(OrderItem item, UUID orderId) {
        return OrderItemEntity.builder()
                .id(UUID.randomUUID())
                .orderId(orderId)
                .productId(item.productId())
                .productName(item.productName())
                .quantity(item.quantity())
                .unitPrice(item.unitPrice().amount())
                .currency(item.unitPrice().currency())
                .build();
    }

    public Order toDomain(OrderEntity entity) {
        return Order.builder()
                .id(entity.getId())
                .customerId(entity.getCustomerId())
                .customerName(entity.getCustomerName())
                .shippingAddress(new ShippingAddress(
                        entity.getShippingStreet(),
                        entity.getShippingCity(),
                        entity.getShippingCountry(),
                        entity.getShippingZip()))
                .warehouseId(entity.getWarehouseId())
                .totalAmount(new Money(entity.getTotalAmount(), entity.getCurrency()))
                .paymentTransactionId(entity.getPaymentTxId())
                .status(OrderStatus.valueOf(entity.getStatus()))
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
