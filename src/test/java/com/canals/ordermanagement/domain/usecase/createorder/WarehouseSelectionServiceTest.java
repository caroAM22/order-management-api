package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WarehouseSelectionServiceTest {

    private WarehouseSelectionService service;

    private static final Coordinates NYC = new Coordinates(40.7128, -74.0060);
    private static final Coordinates LA = new Coordinates(34.0522, -118.2437);
    private static final Coordinates CHICAGO = new Coordinates(41.8781, -87.6298);

    @BeforeEach
    void setUp() {
        service = new WarehouseSelectionService();
    }

    @Test
    void shouldSelectCloserWarehouse() {
        Warehouse nycWarehouse = new Warehouse(UUID.randomUUID(), "NYC Warehouse", NYC);
        Warehouse laWarehouse = new Warehouse(UUID.randomUUID(), "LA Warehouse", LA);

        Warehouse result = service.selectCloser(nycWarehouse, laWarehouse, NYC);

        assertEquals("NYC Warehouse", result.name());
    }

    @Test
    void shouldSelectLAWarehouseWhenShippingToLA() {
        Warehouse nycWarehouse = new Warehouse(UUID.randomUUID(), "NYC Warehouse", NYC);
        Warehouse laWarehouse = new Warehouse(UUID.randomUUID(), "LA Warehouse", LA);

        Warehouse result = service.selectCloser(nycWarehouse, laWarehouse, LA);

        assertEquals("LA Warehouse", result.name());
    }

    @Test
    void shouldCalculateHaversineDistanceCorrectly() {
        double distance = service.haversineDistance(NYC, LA);
        assertTrue(distance > 3900 && distance < 4000,
                "NYC to LA should be ~3944 km, got: " + distance);
    }

    @Test
    void shouldReturnZeroDistanceForSamePoint() {
        double distance = service.haversineDistance(NYC, NYC);
        assertEquals(0.0, distance, 0.001);
    }

    @Test
    void shouldSelectCloserWithThreeWarehouses() {
        Warehouse nycWarehouse = new Warehouse(UUID.randomUUID(), "NYC Warehouse", NYC);
        Warehouse laWarehouse = new Warehouse(UUID.randomUUID(), "LA Warehouse", LA);
        Warehouse chicagoWarehouse = new Warehouse(UUID.randomUUID(), "Chicago Warehouse", CHICAGO);

        // Simulate Flux.reduce behavior: reduce three warehouses to closest
        Warehouse firstReduction = service.selectCloser(nycWarehouse, laWarehouse, NYC);
        Warehouse finalResult = service.selectCloser(firstReduction, chicagoWarehouse, NYC);

        assertEquals("NYC Warehouse", finalResult.name());
    }
}
