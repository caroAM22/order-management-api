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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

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
        CreateOrderCommand normalized = normalizeCommand(command);

        return geocodingPort.geocode(normalized.shippingAddress())
                .flatMap(coords -> selectWarehouse(normalized, coords))
                .flatMap(warehouse -> buildOrderItems(normalized.items())
                        .collectList()
                        .flatMap(items -> reserveAndPay(normalized, warehouse, items)));
    }

    private Mono<Warehouse> selectWarehouse(CreateOrderCommand command, Coordinates coords) {
        return warehousePort.findEligible(command.items())
                .reduce((w1, w2) -> warehouseSelectionService.selectCloser(w1, w2, coords))
                .switchIfEmpty(Mono.error(new NoWarehouseAvailableException(
                        "No warehouse has sufficient stock for all requested items")))
                .doOnNext(selected -> log.info("Warehouse selected, customerId={}, warehouseId={}",
                        command.customerId(), selected.id()));
    }

    private Mono<Order> reserveAndPay(CreateOrderCommand command, Warehouse warehouse, List<OrderItem> items) {
        Money totalAmount = calculateTotal(items);
        Order pendingOrder = buildOrder(command, warehouse, totalAmount, OrderStatus.PENDING, null, Instant.now());
        AtomicBoolean stockReserved = new AtomicBoolean(false);
        AtomicBoolean paymentSucceeded = new AtomicBoolean(false);

        return warehousePort.reserveStock(warehouse.id(), command.items())
                .doOnSuccess(ignored -> stockReserved.set(true))
                .then(orderPort.save(pendingOrder, Flux.fromIterable(items)))
                .doOnNext(order -> log.info("Order pending created, orderId={}, customerId={}",
                        order.getId(), command.customerId()))
                .flatMap(savedOrder -> paymentPort.charge(
                                command.creditCardNumber(),
                                totalAmount,
                                "Order for customer " + command.customerName())
                        .flatMap(paymentResult -> {
                            paymentSucceeded.set(true);
                            Order confirmed = copyOrder(
                                    savedOrder,
                                    OrderStatus.CONFIRMED,
                                    paymentResult.transactionId());
                            return orderPort.update(confirmed)
                                    .doOnNext(order -> log.info("Order confirmed, orderId={}, customerId={}",
                                            order.getId(), command.customerId()));
                        })
                        .onErrorResume(ex -> {
                            if (paymentSucceeded.get()) {
                                log.error("Payment captured but order confirmation failed, orderId={}",
                                        savedOrder.getId(), ex);
                                return Mono.error(ex);
                            }
                            return handlePaymentFailure(command, warehouse, savedOrder, ex);
                        }))
                .onErrorResume(ex -> {
                    if (ex instanceof PaymentFailedException || paymentSucceeded.get()) {
                        return Mono.error(ex);
                    }
                    if (!stockReserved.get()) {
                        return Mono.error(ex);
                    }
                    log.warn("Order flow failed, compensating stock reservation, customerId={}, warehouseId={}",
                            command.customerId(), warehouse.id(), ex);
                    return warehousePort.releaseStock(warehouse.id(), command.items())
                            .then(Mono.error(ex));
                });
    }

    private Mono<Order> handlePaymentFailure(CreateOrderCommand command,
                                             Warehouse warehouse,
                                             Order pendingOrder,
                                             Throwable cause) {
        Order failedOrder = copyOrder(pendingOrder, OrderStatus.PAYMENT_FAILED, null);
        PaymentFailedException paymentError = toPaymentFailedException(cause);

        return orderPort.update(failedOrder)
                .doOnNext(order -> log.warn("Order marked as payment failed, orderId={}, customerId={}",
                        order.getId(), command.customerId()))
                .onErrorResume(ex -> {
                    log.error("Failed to mark order as payment failed, orderId={}", pendingOrder.getId(), ex);
                    return Mono.empty();
                })
                .then(warehousePort.releaseStock(warehouse.id(), command.items())
                        .onErrorResume(ex -> {
                            log.error("Failed to release stock after payment failure, warehouseId={}",
                                    warehouse.id(), ex);
                            return Mono.empty();
                        }))
                .then(Mono.error(paymentError));
    }

    private PaymentFailedException toPaymentFailedException(Throwable cause) {
        if (cause instanceof PaymentFailedException paymentFailedException) {
            return paymentFailedException;
        }
        return new PaymentFailedException("Payment failed");
    }

    private CreateOrderCommand normalizeCommand(CreateOrderCommand command) {
        List<ItemRequest> normalizedItems = normalizeItems(command.items());
        return new CreateOrderCommand(
                command.customerId(),
                command.customerName(),
                command.creditCardNumber(),
                command.shippingAddress(),
                normalizedItems);
    }

    private List<ItemRequest> normalizeItems(List<ItemRequest> items) {
        Map<UUID, Integer> quantities = new LinkedHashMap<>();
        for (ItemRequest item : items) {
            quantities.merge(item.productId(), item.quantity(), Integer::sum);
        }
        return quantities.entrySet().stream()
                .map(entry -> new ItemRequest(entry.getKey(), entry.getValue()))
                .toList();
    }

    private Money calculateTotal(List<OrderItem> items) {
        return items.stream()
                .map(OrderItem::totalPrice)
                .reduce(Money::add)
                .orElse(new Money(BigDecimal.ZERO, "USD"));
    }

    private Order buildOrder(CreateOrderCommand command,
                             Warehouse warehouse,
                             Money totalAmount,
                             OrderStatus status,
                             String paymentTransactionId,
                             Instant createdAt) {
        return Order.builder()
                .id(UUID.randomUUID())
                .customerId(command.customerId())
                .customerName(command.customerName())
                .shippingAddress(command.shippingAddress())
                .warehouseId(warehouse.id())
                .totalAmount(totalAmount)
                .paymentTransactionId(paymentTransactionId)
                .status(status)
                .createdAt(createdAt)
                .build();
    }

    private Order copyOrder(Order order, OrderStatus status, String paymentTransactionId) {
        return Order.builder()
                .id(order.getId())
                .customerId(order.getCustomerId())
                .customerName(order.getCustomerName())
                .shippingAddress(order.getShippingAddress())
                .warehouseId(order.getWarehouseId())
                .totalAmount(order.getTotalAmount())
                .paymentTransactionId(paymentTransactionId)
                .status(status)
                .createdAt(order.getCreatedAt())
                .build();
    }

    private Flux<OrderItem> buildOrderItems(List<ItemRequest> items) {
        return Flux.fromIterable(items)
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
