package com.canals.ordermanagement.application.config;

import com.canals.ordermanagement.domain.model.order.gateways.OrderPort;
import com.canals.ordermanagement.domain.model.payment.gateways.PaymentPort;
import com.canals.ordermanagement.domain.model.product.gateways.ProductPort;
import com.canals.ordermanagement.domain.model.shipping.gateways.GeocodingPort;
import com.canals.ordermanagement.domain.model.warehouse.gateways.WarehousePort;
import com.canals.ordermanagement.domain.usecase.createorder.CreateOrderUseCase;
import com.canals.ordermanagement.domain.usecase.createorder.WarehouseSelectionService;
import com.canals.ordermanagement.infrastructure.drivenadapters.geocoding.MockGeocodingAdapter;
import com.canals.ordermanagement.infrastructure.drivenadapters.payment.MockPaymentAdapter;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters.OrderAdapter;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters.ProductAdapter;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.adapters.WarehouseAdapter;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.OrderEntityMapper;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.ProductRowMapper;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.mapper.WarehouseRowMapper;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories.OrderItemR2dbcRepository;
import com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.repositories.OrderR2dbcRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.r2dbc.spi.ConnectionFactory;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.transaction.ReactiveTransactionManager;
import org.springframework.transaction.reactive.TransactionalOperator;

@Configuration
public class ApplicationConfig {

    @Bean
    public WarehouseSelectionService warehouseSelectionService() {
        return new WarehouseSelectionService();
    }

    @Bean
    public GeocodingPort geocodingPort() {
        return new MockGeocodingAdapter();
    }

    @Bean
    public PaymentPort paymentPort(@Value("${payment.mock.fail-rate:0.0}") double failRate) {
        return new MockPaymentAdapter(failRate);
    }

    @Bean
    public OrderPort orderPort(OrderR2dbcRepository orderR2dbc,
                               OrderItemR2dbcRepository orderItemR2dbc) {
        return new OrderAdapter(orderR2dbc, orderItemR2dbc, new OrderEntityMapper());
    }

    @Bean
    public WarehousePort warehousePort(DatabaseClient databaseClient,
                                       TransactionalOperator transactionalOperator) {
        return new WarehouseAdapter(databaseClient, new WarehouseRowMapper(), transactionalOperator);
    }

    @Bean
    public ReactiveTransactionManager transactionManager(ConnectionFactory connectionFactory) {
        return new org.springframework.r2dbc.connection.R2dbcTransactionManager(connectionFactory);
    }

    @Bean
    public TransactionalOperator transactionalOperator(ReactiveTransactionManager transactionManager) {
        return TransactionalOperator.create(transactionManager);
    }

    @Bean
    public ProductPort productPort(DatabaseClient databaseClient) {
        return new ProductAdapter(databaseClient, new ProductRowMapper());
    }

    @Bean
    public CreateOrderUseCase createOrderUseCase(OrderPort orderPort,
                                                 WarehousePort warehousePort,
                                                 ProductPort productPort,
                                                 GeocodingPort geocodingPort,
                                                 PaymentPort paymentPort,
                                                 WarehouseSelectionService warehouseSelectionService) {
        return new CreateOrderUseCase(
                orderPort,
                warehousePort,
                productPort,
                geocodingPort,
                paymentPort,
                warehouseSelectionService);
    }
}
