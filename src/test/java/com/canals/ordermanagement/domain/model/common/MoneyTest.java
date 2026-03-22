package com.canals.ordermanagement.domain.model.common;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MoneyTest {

    @Test
    void shouldCreateMoneyWithValidValues() {
        Money money = new Money(new BigDecimal("99.99"), "USD");
        assertEquals(new BigDecimal("99.99"), money.amount());
        assertEquals("USD", money.currency());
    }

    @Test
    void shouldRejectNegativeAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new Money(new BigDecimal("-1"), "USD"));
    }

    @Test
    void shouldRejectNullAmount() {
        assertThrows(IllegalArgumentException.class,
                () -> new Money(null, "USD"));
    }

    @Test
    void shouldRejectBlankCurrency() {
        assertThrows(IllegalArgumentException.class,
                () -> new Money(BigDecimal.TEN, ""));
    }

    @Test
    void shouldAddSameCurrency() {
        Money a = new Money(new BigDecimal("10.00"), "USD");
        Money b = new Money(new BigDecimal("5.50"), "USD");
        Money result = a.add(b);

        assertEquals(new BigDecimal("15.50"), result.amount());
        assertEquals("USD", result.currency());
    }

    @Test
    void shouldRejectAddDifferentCurrencies() {
        Money usd = new Money(BigDecimal.TEN, "USD");
        Money eur = new Money(BigDecimal.ONE, "EUR");

        assertThrows(IllegalArgumentException.class, () -> usd.add(eur));
    }

    @Test
    void shouldMultiplyByQuantity() {
        Money price = new Money(new BigDecimal("29.99"), "USD");
        Money total = price.multiply(3);

        assertEquals(new BigDecimal("89.97"), total.amount());
        assertEquals("USD", total.currency());
    }

    @Test
    void shouldAllowZeroAmount() {
        Money zero = new Money(BigDecimal.ZERO, "USD");
        assertEquals(BigDecimal.ZERO, zero.amount());
    }
}
