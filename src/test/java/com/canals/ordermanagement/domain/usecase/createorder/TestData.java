package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderStatus;
import com.canals.ordermanagement.domain.model.payment.PaymentResult;
import com.canals.ordermanagement.domain.model.product.Product;
import com.canals.ordermanagement.domain.model.shipping.Coordinates;
import com.canals.ordermanagement.domain.model.shipping.ShippingAddress;
import com.canals.ordermanagement.domain.model.warehouse.Warehouse;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class TestData {

    // --- IDs ---
    public static final UUID CUSTOMER_ID = UUID.fromString("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
    public static final UUID LAPTOP_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    public static final UUID MOUSE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    public static final UUID KEYBOARD_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    public static final UUID UNKNOWN_PRODUCT_ID = UUID.fromString("99999999-9999-9999-9999-999999999999");
    public static final UUID NYC_WAREHOUSE_ID = UUID.fromString("aaaa1111-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    public static final UUID LA_WAREHOUSE_ID = UUID.fromString("bbbb2222-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    // --- Coordinates ---
    public static final Coordinates NYC_COORDS = new Coordinates(40.7128, -74.0060);
    public static final Coordinates LA_COORDS = new Coordinates(34.0522, -118.2437);

    // --- Products ---
    public static final Product LAPTOP = new Product(LAPTOP_ID, "Laptop", new Money(new BigDecimal("999.99"), "USD"));
    public static final Product MOUSE = new Product(MOUSE_ID, "Mouse", new Money(new BigDecimal("29.99"), "USD"));
    public static final Product KEYBOARD = new Product(KEYBOARD_ID, "Keyboard", new Money(new BigDecimal("79.99"), "USD"));

    // --- Warehouses ---
    public static final Warehouse NYC_WAREHOUSE = new Warehouse(NYC_WAREHOUSE_ID, "NYC Warehouse", NYC_COORDS);
    public static final Warehouse LA_WAREHOUSE = new Warehouse(LA_WAREHOUSE_ID, "LA Warehouse", LA_COORDS);

    // --- Shipping ---
    public static final ShippingAddress LA_ADDRESS = new ShippingAddress("456 Sunset Blvd", "Los Angeles", "US", "90028");
    public static final ShippingAddress NYC_ADDRESS = new ShippingAddress("100 Broadway", "New York", "US", "10001");

    // --- Payment ---
    public static final String CREDIT_CARD = "4111111111111111";
    public static final PaymentResult PAYMENT_OK = new PaymentResult("txn_abc123");

    // --- Commands ---
    public static CreateOrderCommand commandWithItems(ShippingAddress address, ItemRequest... items) {
        return new CreateOrderCommand(CUSTOMER_ID, "Jane Doe", CREDIT_CARD, address, List.of(items));
    }

    public static CreateOrderCommand laptopAndMouseToLA() {
        return commandWithItems(LA_ADDRESS,
                new ItemRequest(LAPTOP_ID, 1),
                new ItemRequest(MOUSE_ID, 2));
    }

    public static CreateOrderCommand laptopToNYC() {
        return commandWithItems(NYC_ADDRESS,
                new ItemRequest(LAPTOP_ID, 1));
    }

    public static CreateOrderCommand unknownProductCommand() {
        return commandWithItems(LA_ADDRESS,
                new ItemRequest(UNKNOWN_PRODUCT_ID, 1));
    }

    // --- Order stub for save mock ---
    public static Order confirmedOrder(UUID warehouseId, Money totalAmount) {
        return Order.builder()
                .id(UUID.randomUUID())
                .customerId(CUSTOMER_ID)
                .customerName("Jane Doe")
                .shippingAddress(LA_ADDRESS)
                .warehouseId(warehouseId)
                .totalAmount(totalAmount)
                .paymentTransactionId(PAYMENT_OK.transactionId())
                .status(OrderStatus.CONFIRMED)
                .createdAt(Instant.now())
                .build();
    }
}
