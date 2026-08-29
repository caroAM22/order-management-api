package com.canals.ordermanagement.infrastructure.entrypoints.rest.api;

import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.ErrorResponse;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import reactor.core.publisher.Mono;

@Tag(name = "Orders", description = "Order management endpoints")
public interface OrderApiSpec {

    @PostMapping("/orders")
    @Operation(
        summary = "Create a new order",
        description = "Creates an order by selecting the closest warehouse with sufficient stock for all requested items"
    )
    @ApiResponse(
        responseCode = "201",
        description = "Order created successfully",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = OrderResponse.class)
        )
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request body",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ErrorResponse.class)
        )
    )
    @ApiResponse(
        responseCode = "402",
        description = "Payment declined",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ErrorResponse.class)
        )
    )
    @ApiResponse(
        responseCode = "422",
        description = "No warehouse has all requested products in stock",
        content = @Content(
            mediaType = "application/json",
            schema = @Schema(implementation = ErrorResponse.class)
        )
    )
    Mono<ResponseEntity<OrderResponse>> createOrder(
        @RequestBody OrderRequest request
    );
}
