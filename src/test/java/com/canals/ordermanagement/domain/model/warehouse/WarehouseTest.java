package com.canals.ordermanagement.domain.model.warehouse;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WarehouseTest {

	private static final UUID WAREHOUSE_ID = UUID.randomUUID();
	private static final String WAREHOUSE_NAME = "NYC Warehouse";
	private static final double LATITUDE = 40.7128;
	private static final double LONGITUDE = -74.0060;

	@Test
	void shouldCreateWarehouseWithCoordinates() {
		var coords = new Coordinates(LATITUDE, LONGITUDE);
		var warehouse = new Warehouse(WAREHOUSE_ID, WAREHOUSE_NAME, coords);

		assertNotNull(warehouse);
		assertEquals(WAREHOUSE_ID, warehouse.id());
		assertEquals(WAREHOUSE_NAME, warehouse.name());
		assertEquals(LATITUDE, warehouse.coordinates().latitude(), 0.0001);
		assertEquals(LONGITUDE, warehouse.coordinates().longitude(), 0.0001);
	}

	@Test
	void shouldHandleNegativeLongitude() {
		var coords = new Coordinates(LATITUDE, -118.2437);
		var warehouse = new Warehouse(WAREHOUSE_ID, WAREHOUSE_NAME, coords);

		assertEquals(-118.2437, warehouse.coordinates().longitude(), 0.0001);
	}

	@Test
	void shouldMaintainCoordinatesPrecision() {
		var coords = new Coordinates(40.71281234, -74.00602345);
		var warehouse = new Warehouse(WAREHOUSE_ID, WAREHOUSE_NAME, coords);

		assertEquals(40.71281234, warehouse.coordinates().latitude(), 0.0001);
		assertEquals(-74.00602345, warehouse.coordinates().longitude(), 0.0001);
	}
}
