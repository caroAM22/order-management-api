package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters;

import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderItem;
import com.canals.ordermanagement.domain.model.order.gateways.OrderPort;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.OrderEntityMapper;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories.OrderItemR2dbcRepository;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories.OrderR2dbcRepository;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
public class OrderAdapter implements OrderPort {

    private final OrderR2dbcRepository orderR2dbc;
    private final OrderItemR2dbcRepository orderItemR2dbc;
    private final OrderEntityMapper mapper;

    @Override
    public Mono<Order> save(Order order, Flux<OrderItem> items) {
        return orderR2dbc.save(mapper.toEntity(order))
                .flatMap(saved -> items
                        .map(item -> mapper.toItemEntity(item, saved.getId()))
                        .as(orderItemR2dbc::saveAll)
                        .then()
                        .thenReturn(mapper.toDomain(saved)));
    }

    @Override
    public Mono<Order> update(Order order) {
        var entity = mapper.toEntity(order);
        entity.setNewEntity(false);
        return orderR2dbc.save(entity)
                .map(mapper::toDomain);
    }
}
