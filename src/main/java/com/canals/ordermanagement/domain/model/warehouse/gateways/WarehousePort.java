package com.canals.ordermanagement.domain.model.warehouse.gateways;

import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

public interface WarehousePort {

    Flux<Warehouse> findEligible(List<ItemRequest> items);

    Mono<Void> reserveStock(UUID warehouseId, List<ItemRequest> items);

    Mono<Void> releaseStock(UUID warehouseId, List<ItemRequest> items);
}
