package com.canals.ordermanagement.infrastructure.entrypoints.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class CustomerRequest {

    @NotNull(message = "Customer ID is required")
    private UUID id;

    @NotBlank(message = "Customer name is required")
    private String name;

    @NotBlank(message = "Credit card number is required")
    private String creditCardNumber;
}
