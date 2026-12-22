package br.com.dwnl.spicehub.orders.infrastructure.persistence.mapper;

import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderItem;
import br.com.dwnl.spicehub.orders.infrastructure.persistence.entity.OrderItemJpaEntity;
import br.com.dwnl.spicehub.orders.infrastructure.persistence.entity.OrderJpaEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderJpaMapper {

    public OrderJpaEntity toEntity(Order order){
        OrderJpaEntity entity = new OrderJpaEntity(
                order.getId(),
                order.getUserId(),
                order.getStatus(),
                order.getTotalAmount(),
                order.getCreatedAt(),
                order.getUpdatedAt()
        );

        for (OrderItem item : order.getItems()){
            entity.addItem(toItemEntity(item));
        }

        return entity;
    }

    public Order toDomain(OrderJpaEntity entity){
        List<OrderItem> items = entity.getItems().stream()
                .map(this::toItemDomain)
                .toList();

        return Order.restore(
                entity.getId(),
                entity.getUserId(),
                items,
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    private OrderItemJpaEntity toItemEntity(OrderItem item){
        return new OrderItemJpaEntity(
                item.getId(),
                item.getCartItemId(),
                item.getProductId(),
                item.getVariantId(),
                item.getProductName(),
                item.getVariantQuantity(),
                item.getMeasurementUnit(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getSubtotal()
        );
    }

    private OrderItem toItemDomain(OrderItemJpaEntity entity){
        return OrderItem.restore(
                entity.getId(),
                entity.getCartItemId(),
                entity.getProductId(),
                entity.getVariantId(),
                entity.getProductName(),
                entity.getVariantQuantity(),
                entity.getMeasurementUnit(),
                entity.getQuantity(),
                entity.getUnitPrice()
        );
    }
}
