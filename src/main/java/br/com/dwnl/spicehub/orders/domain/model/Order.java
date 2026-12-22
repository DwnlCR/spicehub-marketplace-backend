package br.com.dwnl.spicehub.orders.domain.model;

import br.com.dwnl.spicehub.orders.domain.exception.InvalidOrderException;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static java.util.Objects.requireNonNull;

@Getter
public class Order {

    private final UUID id;
    private final UUID userId;
    private final List<OrderItem> items;
    private final BigDecimal totalAmount;
    private final Instant createdAt;

    private final OrderStatus status;
    private final Instant updatedAt;

    private Order(UUID id, UUID userId, List<OrderItem> items, OrderStatus status, Instant createdAt, Instant updatedAt){

        this.id = requireNonNull(id);
        this.userId = requireNonNull(userId);
        this.status = requireNonNull(status);
        this.createdAt = requireNonNull(createdAt);
        this.updatedAt = requireNonNull(updatedAt);

        if (items == null || items.isEmpty()){
            throw new InvalidOrderException("order cannot be empty");
        }

        Set<UUID> variantIds = new HashSet<>();

        for (OrderItem item : items){
            if (item == null){
                throw new InvalidOrderException("Order item cannot be null");
            }

            if (!variantIds.add(item.getVariantId())){
                throw new InvalidOrderException("Order cannot contain duplicate variants");
            }
        }

        if (updatedAt.isBefore(createdAt)){
            throw new InvalidOrderException("Invalid order timestamp");
        }

        this.items = List.copyOf(items);

        this.totalAmount = this.items.stream()
                .map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public static Order create(UUID userId, List<OrderItem> items){
        Instant now = Instant.now();

        return new Order(UUID.randomUUID(), userId, items, OrderStatus.PENDING_PAYMENT, now, now);
    }

    public static Order restore(UUID id, UUID userId, List<OrderItem> items, OrderStatus status, Instant createdAt, Instant updatedAt){
        return new Order(id, userId, items, status, createdAt, updatedAt);
    }
}
