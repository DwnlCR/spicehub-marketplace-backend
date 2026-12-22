package br.com.dwnl.spicehub.orders.domain.model;

import br.com.dwnl.spicehub.orders.domain.exception.InvalidOrderException;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Getter
public class OrderItem {

    private final UUID id;
    private final UUID cartItemId;
    private final UUID productId;
    private final UUID variantId;
    private final String productName;
    private final int variantQuantity;
    private final String measurementUnit;
    private final int quantity;
    private final BigDecimal unitPrice;
    private final BigDecimal subtotal;

    private OrderItem(
            UUID id,
            UUID cartItemId,
            UUID productId,
            UUID variantId,
            String productName,
            int variantQuantity,
            String measurementUnit,
            int quantity,
            BigDecimal unitPrice
    ) {
        this.id = requireNonNull(id);
        this.cartItemId = requireNonNull(cartItemId);
        this.productId = requireNonNull(productId);
        this.variantId = requireNonNull(variantId);
        this.productName = requireNonNull(productName);
        this.measurementUnit = requireNonNull(measurementUnit);
        this.unitPrice = requireNonNull(unitPrice);

        if (productName.isBlank() || measurementUnit.isBlank()) {
            throw new InvalidOrderException("Invalid product information");
        }

        if (variantQuantity <= 0) {
            throw new InvalidOrderException("Variant quantity must be greater than zero");
        }

        if (quantity <= 0) {
            throw new InvalidOrderException("Order item quantity must be greater than zero");
        }

        if (unitPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOrderException("Unit price must be greater than zero");
        }

        this.variantQuantity = variantQuantity;
        this.quantity = quantity;
        this.subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public static OrderItem create(
            UUID cartItemId,
            UUID productId,
            UUID variantId,
            String productName,
            int variantQuantity,
            String measurementUnit,
            int quantity,
            BigDecimal unitPrice
    ) {
        return new OrderItem(
                UUID.randomUUID(),
                cartItemId,
                productId,
                variantId,
                productName,
                variantQuantity,
                measurementUnit,
                quantity,
                unitPrice
        );
    }

    public static OrderItem restore(
            UUID id,
            UUID cartItemId,
            UUID productId,
            UUID variantId,
            String productName,
            int variantQuantity,
            String measurementUnit,
            int quantity,
            BigDecimal unitPrice
    ) {
        return new OrderItem(
                id,
                cartItemId,
                productId,
                variantId,
                productName,
                variantQuantity,
                measurementUnit,
                quantity,
                unitPrice
        );
    }
}
