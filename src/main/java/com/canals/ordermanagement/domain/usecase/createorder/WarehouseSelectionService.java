package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;

public class WarehouseSelectionService {

    private static final double EARTH_RADIUS_KM = 6371.0;

    public Warehouse selectCloser(Warehouse w1, Warehouse w2, Coordinates destination) {
        double d1 = haversineDistance(w1.coordinates(), destination);
        double d2 = haversineDistance(w2.coordinates(), destination);
        return d1 <= d2 ? w1 : w2;
    }

    public double haversineDistance(Coordinates from, Coordinates to) {
        double lat1 = Math.toRadians(from.latitude());
        double lat2 = Math.toRadians(to.latitude());
        double deltaLat = Math.toRadians(to.latitude() - from.latitude());
        double deltaLon = Math.toRadians(to.longitude() - from.longitude());

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2)
                + Math.cos(lat1) * Math.cos(lat2)
                * Math.sin(deltaLon / 2) * Math.sin(deltaLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }
}
