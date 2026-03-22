package com.canals.ordermanagement.domain.model.warehouse;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;

import java.util.UUID;

public record Warehouse(UUID id, String name, Coordinates coordinates) {
}
