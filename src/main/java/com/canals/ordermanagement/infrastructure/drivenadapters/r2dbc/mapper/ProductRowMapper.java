package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.product.Product;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;

import java.math.BigDecimal;
import java.util.UUID;

public class ProductRowMapper {

    public Product fromRow(Row row, RowMetadata metadata) {
        return new Product(
                row.get("id", UUID.class),
                row.get("name", String.class),
                new Money(row.get("price", BigDecimal.class),
                          row.get("currency", String.class)));
    }
}
