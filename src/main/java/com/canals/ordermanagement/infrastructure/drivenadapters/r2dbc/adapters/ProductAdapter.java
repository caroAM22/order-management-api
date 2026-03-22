package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters;

import com.canals.ordermanagement.domain.model.product.Product;
import com.canals.ordermanagement.domain.model.product.gateways.ProductPort;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.ProductRowMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.r2dbc.core.DatabaseClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class ProductAdapter implements ProductPort {

    private static final String FIND_BY_ID_SQL = """
            SELECT id, name, price, currency FROM products WHERE id = $1
            """;

    private final DatabaseClient databaseClient;
    private final ProductRowMapper mapper;

    @Override
    public Mono<Product> findById(UUID productId) {
        return databaseClient.sql(FIND_BY_ID_SQL)
                .bind(0, productId)
                .map(mapper::fromRow)
                .one();
    }
}
