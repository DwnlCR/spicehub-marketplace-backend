package br.com.dwnl.spicehub.orders.application.usecase;

import br.com.dwnl.spicehub.cart.domain.model.Cart;
import br.com.dwnl.spicehub.cart.domain.model.CartItem;
import br.com.dwnl.spicehub.cart.domain.repository.CartRepository;
import br.com.dwnl.spicehub.identity.application.port.CurrentUserProvider;
import br.com.dwnl.spicehub.orders.application.dto.CreateOrderCommand;
import br.com.dwnl.spicehub.orders.application.dto.OrderProductSnapshot;
import br.com.dwnl.spicehub.orders.application.exception.EmptyCartException;
import br.com.dwnl.spicehub.orders.application.exception.InvalidOrderSelectionException;
import br.com.dwnl.spicehub.orders.application.exception.OrderVariantNotFoundException;
import br.com.dwnl.spicehub.orders.application.exception.OrderVariantUnavailableException;
import br.com.dwnl.spicehub.orders.application.port.OrderProductQueryPort;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.model.OrderItem;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CreateOrderUseCase {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final OrderProductQueryPort orderProductQueryPort;
    private final CurrentUserProvider currentUserProvider;

    @Transactional
    public Order execute(CreateOrderCommand command){
        Set<UUID> selectedIds = validateSelection(command);

        UUID userId = currentUserProvider.getCurrentUser().id();

        Cart cart = cartRepository.findByUserId(userId)
                .orElseThrow(EmptyCartException::new);

        if (cart.getItems().isEmpty()){
            throw new EmptyCartException();
        }

        List<CartItem> selectedItems = cart.getItems().stream()
                .filter(item -> selectedIds.contains(item.getId()))
                .toList();

        if (selectedItems.size() != selectedIds.size()){
            throw new InvalidOrderSelectionException("One or more selected items do not belong to the cart");
        }

        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : selectedItems){
            UUID variantId = cartItem.getVariantId();

            OrderProductSnapshot product = orderProductQueryPort.findByVariantId(variantId)
                    .orElseThrow(() -> new OrderVariantNotFoundException(variantId));

            if (!product.available()){
                throw new OrderVariantUnavailableException(variantId);
            }

            OrderItem orderItem = OrderItem.create(
                    cartItem.getId(),
                    product.productId(),
                    product.variantId(),
                    product.productName(),
                    product.variantQuantity(),
                    product.measurementUnit(),
                    cartItem.getQuantity(),
                    product.unitPrice()
            );

            orderItems.add(orderItem);
        }

        Order order = Order.create(userId, orderItems);

        return orderRepository.save(order);
    }

    private Set<UUID> validateSelection(CreateOrderCommand command) {
        if (command == null || command.cartItemIds() == null
                || command.cartItemIds().isEmpty()) {
            throw new InvalidOrderSelectionException(
                    "At least one cart item must be selected"
            );
        }

        List<UUID> cartItemIds = new ArrayList<>(command.cartItemIds());

        if (cartItemIds.stream().anyMatch(Objects::isNull)) {
            throw new InvalidOrderSelectionException(
                    "Selected cart item ids cannot contain null"
            );
        }

        Set<UUID> selectedIds = new HashSet<>(cartItemIds);

        if (selectedIds.size() != cartItemIds.size()) {
            throw new InvalidOrderSelectionException(
                    "Selected cart item ids cannot contain duplicates"
            );
        }

        return selectedIds;
    }
}
