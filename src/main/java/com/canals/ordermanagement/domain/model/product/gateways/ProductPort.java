package com.canals.ordermanagement.domain.model.product.gateways;

import com.canals.ordermanagement.domain.model.product.Product;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface ProductPort {

    Mono<Product> findById(UUID productId);
}
