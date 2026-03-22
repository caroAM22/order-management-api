package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories;

import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.entities.OrderItemEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface OrderItemR2dbcRepository extends ReactiveCrudRepository<OrderItemEntity, UUID> {

    Flux<OrderItemEntity> findByOrderId(UUID orderId);
}
