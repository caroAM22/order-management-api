package com.canals.ordermanagement.domain.model.product;

import com.canals.ordermanagement.domain.model.common.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ProductTest {

	private static final UUID PRODUCT_ID = UUID.randomUUID();
	private static final String PRODUCT_NAME = "Laptop";
	private static final String CURRENCY = "USD";
	private static final BigDecimal PRODUCT_PRICE = new BigDecimal("999.99");

	@Test
	void shouldCreateProductWithPrice() {
		var money = new Money(PRODUCT_PRICE, CURRENCY);
		var product = new Product(PRODUCT_ID, PRODUCT_NAME, money);

		assertNotNull(product);
		assertEquals(PRODUCT_ID, product.id());
		assertEquals(PRODUCT_NAME, product.name());
		assertEquals(PRODUCT_PRICE, product.price().amount());
		assertEquals(CURRENCY, product.price().currency());
	}

	@Test
	void shouldHandleVariousProductPrices() {
		var cheapProduct = new Product(UUID.randomUUID(), "Mouse", new Money(BigDecimal.TEN, CURRENCY));
		var expensiveProduct = new Product(UUID.randomUUID(), "Desktop", new Money(new BigDecimal("5000"), CURRENCY));

		assertEquals(BigDecimal.TEN, cheapProduct.price().amount());
		assertEquals(new BigDecimal("5000"), expensiveProduct.price().amount());
	}

	@Test
	void shouldMaintainProductName() {
		var longName = "High Performance Gaming Laptop with RTX Graphics";
		var product = new Product(PRODUCT_ID, longName, new Money(PRODUCT_PRICE, CURRENCY));

		assertEquals(longName, product.name());
	}
}
