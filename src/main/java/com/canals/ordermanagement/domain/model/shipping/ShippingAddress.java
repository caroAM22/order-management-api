package com.canals.ordermanagement.domain.model.shipping;

public record ShippingAddress(
        String street,
        String city,
        String country,
        String zip) {
}
