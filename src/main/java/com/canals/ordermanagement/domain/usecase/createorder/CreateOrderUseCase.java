package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.error.NoWarehouseAvailableException;
import com.canals.ordermanagement.domain.model.error.PaymentFailedException;
import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderItem;
import com.canals.ordermanagement.domain.model.order.OrderStatus;
import com.canals.ordermanagement.domain.model.order.gateways.OrderPort;
import com.canals.ordermanagement.domain.model.payment.gateways.PaymentPort;
import com.canals.ordermanagement.domain.model.product.gateways.ProductPort;
import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.shipping.gateways.GeocodingPort;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import com.canals.ordermanagement.domain.model.warehouse.gateways.WarehousePort;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@RequiredArgsConstructor
public class CreateOrderUseCase {

    private final OrderPort orderPort;
    private final WarehousePort warehousePort;
    private final ProductPort productPort;
    private final GeocodingPort geocodingPort;
    private final PaymentPort paymentPort;
    private final WarehouseSelectionService warehouseSelectionService;

    public Mono<Order> execute(CreateOrderCommand command) {
        return geocodingPort.geocode(command.shippingAddress())
                .flatMap(coords -> selectWarehouse(command, coords))
                .flatMap(warehouse -> reserveAndPay(command, warehouse));
    }

    private Mono<Warehouse> selectWarehouse(CreateOrderCommand command, Coordinates coords) {
        return warehousePort.findEligible(command.items())
                .reduce((w1, w2) -> warehouseSelectionService.selectCloser(w1, w2, coords))
                .switchIfEmpty(Mono.error(new NoWarehouseAvailableException(
                        "No warehouse has sufficient stock for all requested items")))
                .doOnNext(selected -> log.info("Warehouse selected, customerId={}, warehouseId={}",
                        command.customerId(), selected.id()));
    }

    private Mono<Order> reserveAndPay(CreateOrderCommand command, Warehouse warehouse) {
        return warehousePort.reserveStock(warehouse.id(), command.items())
                .then(Mono.defer(() -> calculateTotal(command)
                        .flatMap(totalAmount -> processPayment(command, warehouse, totalAmount))))
                .onErrorResume(PaymentFailedException.class, ex -> {
                    log.warn("Payment failed, compensating stock reservation, customerId={}, warehouseId={}",
                            command.customerId(), warehouse.id());
                    return warehousePort.releaseStock(warehouse.id(), command.items())
                            .then(Mono.error(ex));
                });
    }

    private Mono<Money> calculateTotal(CreateOrderCommand command) {
        return buildOrderItems(command)
                .map(OrderItem::totalPrice)
                .reduce(Money::add)
                .defaultIfEmpty(new Money(BigDecimal.ZERO, "USD"));
    }

    private Mono<Order> processPayment(CreateOrderCommand command, Warehouse warehouse, Money totalAmount) {
        String description = "Order for customer " + command.customerName();

        return paymentPort.charge(command.creditCardNumber(), totalAmount, description)
                .flatMap(paymentResult -> {
                    Order order = Order.builder()
                            .id(UUID.randomUUID())
                            .customerId(command.customerId())
                            .customerName(command.customerName())
                            .shippingAddress(command.shippingAddress())
                            .warehouseId(warehouse.id())
                            .totalAmount(totalAmount)
                            .paymentTransactionId(paymentResult.transactionId())
                            .status(OrderStatus.CONFIRMED)
                            .createdAt(Instant.now())
                            .build();

                    log.info("Order created, orderId={}, customerId={}", order.getId(), command.customerId());
                    return orderPort.save(order, buildOrderItems(command));
                });
    }

    private Flux<OrderItem> buildOrderItems(CreateOrderCommand command) {
        return Flux.fromIterable(command.items())
                .flatMap(this::toOrderItem);
    }

    private Mono<OrderItem> toOrderItem(ItemRequest item) {
        return productPort.findById(item.productId())
                .switchIfEmpty(Mono.error(
                        new IllegalArgumentException("Product not found: " + item.productId())))
                .map(product -> new OrderItem(
                        product.id(),
                        product.name(),
                        item.quantity(),
                        product.price()));
    }
}
