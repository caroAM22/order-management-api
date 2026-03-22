package com.canals.ordermanagement.domain.model.order.gateways;

import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderItem;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface OrderPort {

    Mono<Order> save(Order order, Flux<OrderItem> items);

    Mono<Order> update(Order order);
}
