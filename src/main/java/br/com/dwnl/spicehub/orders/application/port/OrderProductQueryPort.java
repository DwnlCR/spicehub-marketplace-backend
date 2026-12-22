package br.com.dwnl.spicehub.orders.application.port;

import br.com.dwnl.spicehub.orders.application.dto.OrderProductSnapshot;

import java.util.Optional;
import java.util.UUID;

public interface OrderProductQueryPort {

    Optional<OrderProductSnapshot> findByVariantId(UUID variantId);
}
