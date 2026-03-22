package com.canals.ordermanagement.domain.usecase.createorder;

import com.canals.ordermanagement.domain.model.common.Money;
import com.canals.ordermanagement.domain.model.error.NoWarehouseAvailableException;
import com.canals.ordermanagement.domain.model.error.PaymentFailedException;
import com.canals.ordermanagement.domain.model.order.Order;
import com.canals.ordermanagement.domain.model.order.OrderStatus;
import com.canals.ordermanagement.domain.model.order.gateways.OrderPort;
import com.canals.ordermanagement.domain.model.payment.gateways.PaymentPort;
import com.canals.ordermanagement.domain.model.product.gateways.ProductPort;
import com.canals.ordermanagement.domain.model.shipping.gateways.GeocodingPort;
import com.canals.ordermanagement.domain.model.warehouse.gateways.WarehousePort;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderCommand.ItemRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.List;

import static com.canals.ordermanagement.domain.usecase.createorder.TestData.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateOrderUseCaseTest {

    @Mock
    private OrderPort orderPort;
    @Mock
    private WarehousePort warehousePort;
    @Mock
    private ProductPort productPort;
    @Mock
    private GeocodingPort geocodingPort;
    @Mock
    private PaymentPort paymentPort;
    @Spy
    private WarehouseSelectionService warehouseSelectionService;

    @InjectMocks
    private CreateOrderUseCase useCase;

    @Captor
    private ArgumentCaptor<Order> orderCaptor;

    @Captor
    private ArgumentCaptor<List<ItemRequest>> itemsCaptor;

    private void stubProducts(CreateOrderCommand command) {
        command.items().forEach(item -> {
            if (item.productId().equals(LAPTOP_ID)) when(productPort.findById(LAPTOP_ID)).thenReturn(Mono.just(LAPTOP));
            if (item.productId().equals(MOUSE_ID)) when(productPort.findById(MOUSE_ID)).thenReturn(Mono.just(MOUSE));
            if (item.productId().equals(KEYBOARD_ID)) when(productPort.findById(KEYBOARD_ID)).thenReturn(Mono.just(KEYBOARD));
        });
    }

    @Test
    void shouldCreateOrderPickingClosestWarehouse() {
        var command = laptopAndMouseToLA();
        stubProducts(command);

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE, LA_WAREHOUSE));
        when(warehousePort.reserveStock(LA_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command))
                .assertNext(order -> {
                    assertNotNull(order.getId());
                    assertEquals(CUSTOMER_ID, order.getCustomerId());
                    assertEquals(LA_WAREHOUSE_ID, order.getWarehouseId());
                    assertEquals(OrderStatus.CONFIRMED, order.getStatus());
                    assertEquals(PAYMENT_OK.transactionId(), order.getPaymentTransactionId());
                    assertEquals(new BigDecimal("1059.97"), order.getTotalAmount().amount());
                    assertEquals("USD", order.getTotalAmount().currency());
                })
                .verifyComplete();

        verify(warehousePort).reserveStock(LA_WAREHOUSE_ID, command.items());
    }

    @Test
    void shouldPickNYCWarehouseWhenShippingToNYC() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE, LA_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command))
                .assertNext(order -> assertEquals(NYC_WAREHOUSE_ID, order.getWarehouseId()))
                .verifyComplete();
    }

    @Test
    void shouldPickOnlyEligibleWarehouse() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(LA_WAREHOUSE));
        when(warehousePort.reserveStock(LA_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command))
                .assertNext(order -> assertEquals(LA_WAREHOUSE_ID, order.getWarehouseId()))
                .verifyComplete();
    }

    @Test
    void shouldCalculateTotalCorrectly() {
        var command = laptopAndMouseToLA();
        stubProducts(command);

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(LA_WAREHOUSE));
        when(warehousePort.reserveStock(LA_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(orderCaptor.capture(), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command)).expectNextCount(1).verifyComplete();

        Order saved = orderCaptor.getValue();
        assertEquals(new BigDecimal("1059.97"), saved.getTotalAmount().amount());
    }

    @Test
    void shouldSaveOrderWithCorrectStatus() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(orderCaptor.capture())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command)).expectNextCount(1).verifyComplete();

        Order saved = orderCaptor.getValue();
        assertEquals(OrderStatus.CONFIRMED, saved.getStatus());
        assertEquals("Jane Doe", saved.getCustomerName());
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void shouldFailWhenNoWarehouseHasStock() {
        var command = laptopAndMouseToLA();

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.empty());

        StepVerifier.create(useCase.execute(command))
                .expectError(NoWarehouseAvailableException.class)
                .verify();

        verify(warehousePort, never()).reserveStock(any(), any());
        verify(paymentPort, never()).charge(anyString(), any(), anyString());
    }

    @Test
    void shouldReleaseStockWhenPaymentFails() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString()))
                .thenReturn(Mono.error(new PaymentFailedException("Payment declined")));
        when(orderPort.update(orderCaptor.capture())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(warehousePort.releaseStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(command))
                .expectError(PaymentFailedException.class)
                .verify();

        verify(warehousePort).reserveStock(NYC_WAREHOUSE_ID, command.items());
        verify(warehousePort).releaseStock(NYC_WAREHOUSE_ID, command.items());
        assertEquals(OrderStatus.PAYMENT_FAILED, orderCaptor.getValue().getStatus());
    }

    @Test
    void shouldReleaseStockWhenOrderSaveFails() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class)))
                .thenReturn(Mono.error(new RuntimeException("DB write failed")));
        when(warehousePort.releaseStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(command))
                .expectError(RuntimeException.class)
                .verify();

        verify(warehousePort).releaseStock(NYC_WAREHOUSE_ID, command.items());
        verify(paymentPort, never()).charge(anyString(), any(), anyString());
    }

    @Test
    void shouldNotReleaseStockForNonPaymentErrors() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items()))
                .thenReturn(Mono.error(new RuntimeException("DB connection lost")));

        StepVerifier.create(useCase.execute(command))
                .expectError(RuntimeException.class)
                .verify();

        verify(warehousePort, never()).releaseStock(any(), any());
    }

    @Test
    void shouldFailWhenProductNotFound() {
        var command = unknownProductCommand();

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(LA_WAREHOUSE));
        when(productPort.findById(UNKNOWN_PRODUCT_ID)).thenReturn(Mono.empty());

        StepVerifier.create(useCase.execute(command))
                .expectErrorMatches(ex -> ex instanceof IllegalArgumentException
                        && ex.getMessage().contains(UNKNOWN_PRODUCT_ID.toString()))
                .verify();
    }

    @Test
    void shouldFailWhenGeocodingFails() {
        var command = laptopToNYC();

        when(geocodingPort.geocode(NYC_ADDRESS))
                .thenReturn(Mono.error(new RuntimeException("Geocoding service unavailable")));

        StepVerifier.create(useCase.execute(command))
                .expectError(RuntimeException.class)
                .verify();

        verify(warehousePort, never()).findEligible(any());
    }

    @Test
    void shouldChargeCorrectAmount() {
        var command = laptopAndMouseToLA();
        stubProducts(command);
        var expectedTotal = new Money(new BigDecimal("1059.97"), "USD");

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(LA_WAREHOUSE));
        when(warehousePort.reserveStock(LA_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(eq(CREDIT_CARD), eq(expectedTotal), anyString()))
                .thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command)).expectNextCount(1).verifyComplete();

        verify(paymentPort).charge(eq(CREDIT_CARD), eq(expectedTotal), eq("Order for customer Jane Doe"));
    }

    @Test
    void shouldAggregateDuplicateItems() {
        var command = commandWithItems(LA_ADDRESS,
                new ItemRequest(LAPTOP_ID, 1),
                new ItemRequest(LAPTOP_ID, 2));
        stubProducts(command);

        when(geocodingPort.geocode(LA_ADDRESS)).thenReturn(Mono.just(LA_COORDS));
        when(warehousePort.findEligible(any())).thenReturn(Flux.just(LA_WAREHOUSE));
        when(warehousePort.reserveStock(eq(LA_WAREHOUSE_ID), any())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(useCase.execute(command)).expectNextCount(1).verifyComplete();

        verify(warehousePort).findEligible(itemsCaptor.capture());
        verify(warehousePort).reserveStock(eq(LA_WAREHOUSE_ID), itemsCaptor.capture());

        for (List<ItemRequest> normalizedItems : itemsCaptor.getAllValues()) {
            assertEquals(1, normalizedItems.size());
            assertEquals(LAPTOP_ID, normalizedItems.get(0).productId());
            assertEquals(3, normalizedItems.get(0).quantity());
        }
    }

    @Test
    void shouldFailWhenPaymentSucceedsButUpdateFails() {
        var command = laptopToNYC();
        stubProducts(command);

        when(geocodingPort.geocode(NYC_ADDRESS)).thenReturn(Mono.just(NYC_COORDS));
        when(warehousePort.findEligible(command.items())).thenReturn(Flux.just(NYC_WAREHOUSE));
        when(warehousePort.reserveStock(NYC_WAREHOUSE_ID, command.items())).thenReturn(Mono.empty());
        when(orderPort.save(any(Order.class), any(Flux.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        when(paymentPort.charge(anyString(), any(Money.class), anyString())).thenReturn(Mono.just(PAYMENT_OK));
        when(orderPort.update(any(Order.class)))
                .thenReturn(Mono.error(new RuntimeException("DB unavailable during update")));

        StepVerifier.create(useCase.execute(command))
                .expectError(RuntimeException.class)
                .verify();

        verify(paymentPort).charge(anyString(), any(Money.class), anyString());
        verify(warehousePort, never()).releaseStock(any(), any());
    }
}
