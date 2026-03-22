package com.canals.ordermanagement.domain.model.payment.gateways;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.payment.PaymentResult;
import reactor.core.publisher.Mono;

public interface PaymentPort {

    Mono<PaymentResult> charge(String creditCardNumber, Money amount, String description);
}
