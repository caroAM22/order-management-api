package com.canals.ordermanagement.domain.model.product;

import com.canals.ordermanagement.domain.model.common.Money;

import java.util.UUID;

public record Product(UUID id, String name, Money price) {
}
