package com.canals.ordermanagement.domain.model.shipping.gateways;

import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import reactor.core.publisher.Mono;

public interface GeocodingPort {

    Mono<Coordinates> geocode(ShippingAddress address);
}
