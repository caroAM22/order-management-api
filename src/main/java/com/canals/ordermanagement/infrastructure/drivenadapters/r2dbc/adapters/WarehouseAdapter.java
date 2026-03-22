package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters;

import com.canals.ordermanagement.domain.model.error.InsufficientStockException;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import com.canals.ordermanagement.domain.model.warehouse.gateways.WarehousePort;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.WarehouseRowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class WarehouseAdapter implements WarehousePort {

    private static final int MAX_RETRY_ATTEMPTS = 3;

    private static final String FIND_ELIGIBLE_SQL = """
            SELECT w.id, w.name, w.latitude, w.longitude
            FROM warehouses w
            JOIN inventory i ON i.warehouse_id = w.id
            JOIN UNNEST($1::uuid[], $2::int[]) AS req(product_id, quantity)
              ON i.product_id = req.product_id AND i.quantity >= req.quantity
            GROUP BY w.id, w.name, w.latitude, w.longitude
            HAVING COUNT(DISTINCT i.product_id) = $3
            """;

    private static final String RESERVE_STOCK_SQL = """
            UPDATE inventory SET quantity = quantity - $1, version = version + 1
            WHERE warehouse_id = $2 AND product_id = $3
            AND quantity >= $1 AND version = $4
            """;

    private static final String RELEASE_STOCK_SQL = """
            UPDATE inventory SET quantity = quantity + $1, version = version + 1
            WHERE warehouse_id = $2 AND product_id = $3
            """;

    private static final String GET_VERSION_SQL = """
            SELECT version FROM inventory
            WHERE warehouse_id = $1 AND product_id = $2
            """;

    private final DatabaseClient databaseClient;
    private final WarehouseRowMapper mapper;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Flux<Warehouse> findEligible(List<ItemRequest> items) {
        UUID[] productIds = items.stream().map(ItemRequest::productId).toArray(UUID[]::new);
        Integer[] quantities = items.stream().map(ItemRequest::quantity).toArray(Integer[]::new);

        return databaseClient.sql(FIND_ELIGIBLE_SQL)
                .bind(0, productIds)
                .bind(1, quantities)
                .bind(2, items.size())
                .map(mapper::fromRow)
                .all();
    }

    @Override
    public Mono<Void> reserveStock(UUID warehouseId, List<ItemRequest> items) {
        return Flux.fromIterable(items)
                .concatMap(item -> reserveSingleItem(warehouseId, item))
                .then()
                .as(transactionalOperator::transactional);
    }

    @Override
    public Mono<Void> releaseStock(UUID warehouseId, List<ItemRequest> items) {
        return Flux.fromIterable(items)
                .concatMap(item -> databaseClient.sql(RELEASE_STOCK_SQL)
                        .bind(0, item.quantity())
                        .bind(1, warehouseId)
                        .bind(2, item.productId())
                        .fetch().rowsUpdated())
                .then();
    }

    private Mono<Void> reserveSingleItem(UUID warehouseId, ItemRequest item) {
        return databaseClient.sql(GET_VERSION_SQL)
                .bind(0, warehouseId)
                .bind(1, item.productId())
                .map((row, metadata) -> row.get("version", Integer.class))
                .one()
                .flatMap(currentVersion -> databaseClient.sql(RESERVE_STOCK_SQL)
                        .bind(0, item.quantity())
                        .bind(1, warehouseId)
                        .bind(2, item.productId())
                        .bind(3, currentVersion)
                        .fetch().rowsUpdated()
                        .flatMap(rowsUpdated -> {
                            if (rowsUpdated == 0) {
                                return Mono.<Void>error(new InsufficientStockException(
                                        "Concurrent stock update for product " + item.productId()));
                            }
                            return Mono.<Void>empty();
                        }))
                .retryWhen(Retry.backoff(MAX_RETRY_ATTEMPTS, Duration.ofMillis(50))
                        .filter(ex -> ex instanceof InsufficientStockException)
                        .onRetryExhaustedThrow((spec, signal) ->
                                new InsufficientStockException(
                                        "Failed to reserve stock after " + MAX_RETRY_ATTEMPTS + " attempts")));
    }
}
