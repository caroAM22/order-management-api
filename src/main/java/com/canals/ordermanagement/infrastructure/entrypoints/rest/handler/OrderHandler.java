package com.canals.ordermanagement.infrastructure.entrypoints.rest.handler;

import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderUseCase;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.api.OrderApiSpec;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.OrderResponse;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.mapper.OrderMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequiredArgsConstructor
public class OrderHandler implements OrderApiSpec {

    private final CreateOrderUseCase createOrderUseCase;
    private final OrderMapper orderMapper;

    @Override
    public Mono<ResponseEntity<OrderResponse>> createOrder(@Valid OrderRequest request) {
        log.info("POST /orders received, customerId={}", request.getCustomer().getId());

        return createOrderUseCase.execute(orderMapper.toCommand(request))
                .map(order -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(orderMapper.toOrderResponse(order)))
                .doOnError(error -> log.error("Error creating order", error));
    }
}
