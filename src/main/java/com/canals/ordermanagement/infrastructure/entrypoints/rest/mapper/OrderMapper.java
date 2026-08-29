package com.canals.ordermanagement.infrastructure.entrypoints.rest.mapper;

import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.CreateOrderRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.CreateOrderResponse;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderItemRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderResponse;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.ShippingAddressRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

@Mapper(componentModel = "spring")
public interface OrderMapper {

    OrderMapper INSTANCE = Mappers.getMapper(OrderMapper.class);

    ShippingAddress toShippingAddress(ShippingAddressRequest request);

    ItemRequest toItemRequest(OrderItemRequest request);

    @Mapping(source = "id", target = "orderId")
    @Mapping(target = "status", expression = "java(order.getStatus().name())")
    @Mapping(source = "totalAmount.amount", target = "totalAmount")
    @Mapping(source = "totalAmount.currency", target = "currency")
    @Mapping(source = "paymentTransactionId", target = "paymentTransactionId")
    CreateOrderResponse toResponse(Order order);

    default OrderResponse toOrderResponse(Order order) {
        CreateOrderResponse response = toResponse(order);
        return OrderResponse.builder()
                .orderId(response.getOrderId())
                .status(response.getStatus())
                .warehouseId(response.getWarehouseId())
                .totalAmount(response.getTotalAmount())
                .currency(response.getCurrency())
                .paymentTransactionId(response.getPaymentTransactionId())
                .createdAt(response.getCreatedAt())
                .build();
    }

    default CreateOrderCommand toCommand(CreateOrderRequest request) {
        return new CreateOrderCommand(
                request.getCustomer().getId(),
                request.getCustomer().getName(),
                request.getCustomer().getCreditCardNumber(),
                toShippingAddress(request.getShippingAddress()),
                request.getItems().stream()
                        .map(this::toItemRequest)
                        .toList());
    }

    default CreateOrderCommand toCommand(OrderRequest request) {
        return new CreateOrderCommand(
                request.getCustomer().getId(),
                request.getCustomer().getName(),
                request.getCustomer().getCreditCardNumber(),
                toShippingAddress(request.getShippingAddress()),
                request.getItems().stream()
                        .map(this::toItemRequest)
                        .toList());
    }
}
