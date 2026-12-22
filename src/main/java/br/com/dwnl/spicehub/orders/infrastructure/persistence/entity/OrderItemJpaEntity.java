package br.com.dwnl.spicehub.orders.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Entity
@Table(name = "order_items")
@NoArgsConstructor
public class OrderItemJpaEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    private OrderJpaEntity order;

    @Column(name = "cart_item_id", nullable = false, updatable = false)
    private UUID cartItemId;

    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;

    @Column(name = "variant_id", nullable = false, updatable = false)
    private UUID variantId;

    @Column(name = "product_name", nullable = false, length = 150, updatable = false)
    private String productName;

    @Column(name = "variant_quantity", nullable = false, updatable = false)
    private int variantQuantity;

    @Column(name = "measurement_unit", nullable = false, length = 20, updatable = false)
    private String measurementUnit;

    @Column(nullable = false, updatable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2, updatable = false)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 24, scale = 2, updatable = false)
    private BigDecimal subtotal;

    public OrderItemJpaEntity(
            UUID id,
            UUID cartItemId,
            UUID productId,
            UUID variantId,
            String productName,
            int variantQuantity,
            String measurementUnit,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal
    ) {
        this.id = id;
        this.cartItemId = cartItemId;
        this.productId = productId;
        this.variantId = variantId;
        this.productName = productName;
        this.variantQuantity = variantQuantity;
        this.measurementUnit = measurementUnit;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.subtotal = subtotal;
    }

    void setOrder(OrderJpaEntity order) {
        this.order = order;
    }
}