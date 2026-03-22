package com.canals.ordermanagement.infrastructure.drivenadapters.r2dbc.entities;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table("orders")
public class OrderEntity implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column("customer_id")
    private UUID customerId;

    @Column("customer_name")
    private String customerName;

    @Column("shipping_street")
    private String shippingStreet;

    @Column("shipping_city")
    private String shippingCity;

    @Column("shipping_country")
    private String shippingCountry;

    @Column("shipping_zip")
    private String shippingZip;

    @Column("warehouse_id")
    private UUID warehouseId;

    @Column("total_amount")
    private BigDecimal totalAmount;

    @Column("currency")
    private String currency;

    @Column("payment_tx_id")
    private String paymentTxId;

    @Column("status")
    private String status;

    @Column("created_at")
    private Instant createdAt;

    @Transient
    @Builder.Default
    private boolean newEntity = true;

    @Override
    public boolean isNew() {
        return newEntity;
    }
}
