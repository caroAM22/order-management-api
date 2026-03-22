package com.canals.ordermanagement.infrastructure.drivenadapters.geocoding;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import com.canals.ordermanagement.domain.model.shipping.gateways.GeocodingPort;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.util.Map;

@Slf4j
public class MockGeocodingAdapter implements GeocodingPort {

    private static final Map<String, Coordinates> KNOWN_CITIES = Map.of(
            "new york", new Coordinates(40.7128, -74.0060),
            "los angeles", new Coordinates(34.0522, -118.2437),
            "chicago", new Coordinates(41.8781, -87.6298),
            "houston", new Coordinates(29.7604, -95.3698),
            "miami", new Coordinates(25.7617, -80.1918),
            "seattle", new Coordinates(47.6062, -122.3321),
            "denver", new Coordinates(39.7392, -104.9903),
            "bogota", new Coordinates(4.7110, -74.0721),
            "london", new Coordinates(51.5074, -0.1278),
            "tokyo", new Coordinates(35.6762, 139.6503));

    @Override
    public Mono<Coordinates> geocode(ShippingAddress address) {
        return Mono.fromCallable(() -> {
            String cityKey = address.city().toLowerCase().trim();
            Coordinates coords = KNOWN_CITIES.get(cityKey);

            if (coords != null) {
                log.debug("Geocoded '{}' to ({}, {})", cityKey, coords.latitude(), coords.longitude());
                return coords;
            }

            int hash = cityKey.hashCode();
            double lat = ((hash & 0xFFFF) % 18000 - 9000) / 100.0;
            double lng = ((hash >>> 16) % 36000 - 18000) / 100.0;
            log.debug("Geocoded unknown '{}' to fallback ({}, {})", cityKey, lat, lng);
            return new Coordinates(lat, lng);
        });
    }
}
