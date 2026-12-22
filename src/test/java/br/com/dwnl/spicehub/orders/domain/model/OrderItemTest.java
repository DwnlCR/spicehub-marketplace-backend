package br.com.dwnl.spicehub.orders.domain.model;

import br.com.dwnl.spicehub.orders.domain.exception.InvalidOrderException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class OrderItemTest {

    private final UUID cartItemId = UUID.randomUUID();
    private final UUID productId = UUID.randomUUID();
    private final UUID variantId = UUID.randomUUID();

    @Test
    void shouldCreateOrderItem() {
        OrderItem item = OrderItem.create(
                cartItemId,
                productId,
                variantId,
                "Canela",
                100,
                "G",
                3,
                new BigDecimal("12.50")
        );

        assertNotNull(item.getId());
        assertEquals(cartItemId, item.getCartItemId());
        assertEquals(productId, item.getProductId());
        assertEquals(variantId, item.getVariantId());
        assertEquals("Canela", item.getProductName());
        assertEquals(100, item.getVariantQuantity());
        assertEquals("G", item.getMeasurementUnit());
        assertEquals(3, item.getQuantity());
        assertEquals(new BigDecimal("12.50"), item.getUnitPrice());
        assertEquals(new BigDecimal("37.50"), item.getSubtotal());
    }

    @Test
    void shouldRestoreOrderItem() {
        UUID id = UUID.randomUUID();

        OrderItem item = OrderItem.restore(
                id,
                cartItemId,
                productId,
                variantId,
                "Canela",
                100,
                "G",
                2,
                new BigDecimal("12.50")
        );

        assertEquals(id, item.getId());
        assertEquals(cartItemId, item.getCartItemId());
        assertEquals(new BigDecimal("25.00"), item.getSubtotal());
    }

    @Test
    void shouldRejectNullCartItemId() {
        assertThrows(NullPointerException.class, () ->
                OrderItem.create(
                        null,
                        productId,
                        variantId,
                        "Canela",
                        100,
                        "G",
                        2,
                        new BigDecimal("12.50")
                )
        );
    }

    @Test
    void shouldRejectInvalidQuantity() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        "Canela",
                        100,
                        "G",
                        0,
                        new BigDecimal("12.50")
                )
        );
    }

    @Test
    void shouldRejectInvalidVariantQuantity() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        "Canela",
                        0,
                        "G",
                        2,
                        new BigDecimal("12.50")
                )
        );
    }

    @Test
    void shouldRejectZeroUnitPrice() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        "Canela",
                        100,
                        "G",
                        2,
                        BigDecimal.ZERO
                )
        );
    }

    @Test
    void shouldRejectNegativeUnitPrice() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        "Canela",
                        100,
                        "G",
                        2,
                        new BigDecimal("-12.50")
                )
        );
    }

    @Test
    void shouldRejectBlankProductName() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        " ",
                        100,
                        "G",
                        2,
                        new BigDecimal("12.50")
                )
        );
    }

    @Test
    void shouldRejectBlankMeasurementUnit() {
        assertThrows(InvalidOrderException.class, () ->
                OrderItem.create(
                        cartItemId,
                        productId,
                        variantId,
                        "Canela",
                        100,
                        " ",
                        2,
                        new BigDecimal("12.50")
                )
        );
    }
}