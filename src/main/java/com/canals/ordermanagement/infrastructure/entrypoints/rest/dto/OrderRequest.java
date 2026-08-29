package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * API request with OpenAPI documentation.
 * Equivalent to CreateOrderRequest but with schema annotations.
 */
@Data
@Schema(
    name = "OrderRequest",
    description = "Request to create a new order",
    example = """
        {
          "customer": {
            "id": "550e8400-e29b-41d4-a716-446655440000",
            "name": "John Doe"
          },
          "shippingAddress": {
            "street": "123 Main St",
            "city": "New York",
            "country": "USA",
            "zip": "10001"
          },
          "items": [
            {
              "productId": "550e8400-e29b-41d4-a716-446655440001",
              "quantity": 2
            }
          ]
        }
    """
)
public class OrderRequest {

    @NotNull(message = "Customer is required")
    @Valid
    @Schema(description = "Customer information")
    private CustomerRequest customer;

    @NotNull(message = "Shipping address is required")
    @Valid
    @Schema(description = "Shipping address")
    private ShippingAddressRequest shippingAddress;

    @NotEmpty(message = "At least one item is required")
    @Valid
    @Schema(description = "Order items (at least 1 required)")
    private List<OrderItemRequest> items;
}
