package com.canals.ordermanagement.infrastructure.drivenadapters.payment;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.error.PaymentFailedException;
import com.canals.ordermanagement.domain.model.payment.PaymentResult;
import com.canals.ordermanagement.domain.model.payment.gateways.PaymentPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import reactor.core.publisher.Mono;

import java.util.UUID;

@Slf4j
public class MockPaymentAdapter implements PaymentPort {

    private final double failRate;

    public MockPaymentAdapter(@Value("${payment.mock.fail-rate:0.0}") double failRate) {
        this.failRate = failRate;
    }

    @Override
    public Mono<PaymentResult> charge(String creditCardNumber, Money amount, String description) {
        return Mono.fromCallable(() -> {
            if (Math.random() < failRate) {
                throw new PaymentFailedException("Payment declined");
            }

            String txId = "txn_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            return new PaymentResult(txId);
        });
    }
}
