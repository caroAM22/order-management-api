package com.canals.ordermanagement.infrastructure.entrypoints.rest.handler;

import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderUseCase;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.CreateOrderRequest;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.dto.CreateOrderResponse;
import com.canals.ordermanagement.infrastructure.entrypoints.rest.mapper.OrderMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@Slf4j
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderHandler {

    private final CreateOrderUseCase createOrderUseCase;
    private final OrderMapper orderMapper;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<CreateOrderResponse> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        log.info("POST /orders received, customerId={}", request.getCustomer().getId());

        return createOrderUseCase.execute(orderMapper.toCommand(request))
                .map(orderMapper::toResponse);
    }
}
