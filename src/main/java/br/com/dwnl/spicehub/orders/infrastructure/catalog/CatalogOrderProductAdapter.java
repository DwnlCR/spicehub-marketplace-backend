package br.com.dwnl.spicehub.orders.infrastructure.catalog;

import br.com.dwnl.spicehub.catalog.domain.model.ProductStatus;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductVariantRepository;
import br.com.dwnl.spicehub.orders.application.dto.OrderProductSnapshot;
import br.com.dwnl.spicehub.orders.application.port.OrderProductQueryPort;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CatalogOrderProductAdapter implements OrderProductQueryPort {

    private final ProductVariantRepository productVariantRepository;
    private final ProductRepository productRepository;

    @Override
    @Transactional
    public Optional<OrderProductSnapshot> findByVariantId(UUID variantId) {
        return productVariantRepository.findById(variantId)
                .flatMap(variant -> productRepository.findById(variant.getProductId())
                        .map(product -> new OrderProductSnapshot(
                                product.getId(),
                                variant.getId(),
                                product.getName(),
                                variant.getQuantity(),
                                variant.getMeasurementUnit().name(),
                                variant.getPrice(),
                                product.getStatus() == ProductStatus.ACTIVE && variant.getAvailability() == VariantAvailability.AVAILABLE
                        )));
    }
}
