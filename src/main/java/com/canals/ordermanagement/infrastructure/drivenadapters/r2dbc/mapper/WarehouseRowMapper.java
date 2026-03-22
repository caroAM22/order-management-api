package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import io.r2dbc.spi.Row;
import io.r2dbc.spi.RowMetadata;

import java.math.BigDecimal;
import java.util.UUID;

public class WarehouseRowMapper {

    public Warehouse fromRow(Row row, RowMetadata metadata) {
        return new Warehouse(
                row.get("id", UUID.class),
                row.get("name", String.class),
                new Coordinates(
                        row.get("latitude", BigDecimal.class).doubleValue(),
                        row.get("longitude", BigDecimal.class).doubleValue()));
    }
}
