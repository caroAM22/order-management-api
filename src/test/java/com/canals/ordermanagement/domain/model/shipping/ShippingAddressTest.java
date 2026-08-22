package com.canals.ordermanagement.domain.model.shipping;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class ShippingAddressTest {

	private static final String STREET = "123 Main St";
	private static final String CITY = "New York";
	private static final String COUNTRY = "USA";
	private static final String ZIP = "10001";

	@Test
	void shouldCreateAddressWithAllFields() {
		var address = new ShippingAddress(STREET, CITY, COUNTRY, ZIP);

		assertNotNull(address);
		assertEquals(STREET, address.street());
		assertEquals(CITY, address.city());
		assertEquals(COUNTRY, address.country());
		assertEquals(ZIP, address.zip());
	}

	@Test
	void shouldHandleInternationalAddresses() {
		var bogoAddress = new ShippingAddress("Cra 7 #22-45", "Bogota", "Colombia", "050001");

		assertEquals("Bogota", bogoAddress.city());
		assertEquals("Colombia", bogoAddress.country());
	}

	@Test
	void shouldMaintainStreetInformation() {
		var longStreet = "1600 Pennsylvania Avenue NW";
		var address = new ShippingAddress(longStreet, CITY, COUNTRY, ZIP);

		assertEquals(longStreet, address.street());
	}

	@Test
	void shouldPreserveZipCodeFormat() {
		var address = new ShippingAddress(STREET, CITY, COUNTRY, "10001-1234");

		assertEquals("10001-1234", address.zip());
	}
}
