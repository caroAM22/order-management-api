package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories;

import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.entities.OrderEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface OrderR2dbcRepository extends ReactiveCrudRepository<OrderEntity, UUID> {
}
