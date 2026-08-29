package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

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
public class CreateOrderRequest {

    @NotNull(message = "Customer is required")
    @Valid
    private CustomerRequest customer;

    @NotNull(message = "Shipping address is required")
    @Valid
    private ShippingAddressRequest shippingAddress;

    @NotEmpty(message = "At least one item is required")
    @Valid
    private List<OrderItemRequest> items;
}
