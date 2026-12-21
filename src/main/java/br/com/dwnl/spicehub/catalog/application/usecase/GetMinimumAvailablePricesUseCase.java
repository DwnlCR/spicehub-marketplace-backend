package br.com.dwnl.spicehub.catalog.application.usecase;

import br.com.dwnl.spicehub.catalog.domain.repository.ProductVariantRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class GetMinimumAvailablePricesUseCase {

    private final ProductVariantRepository productVariantRepository;

    public GetMinimumAvailablePricesUseCase(ProductVariantRepository productVariantRepository) {
        this.productVariantRepository = productVariantRepository;
    }

    public Map<UUID, BigDecimal> execute(List<UUID> productIds){
        return productVariantRepository.findMinimumAvailablePricesByProductIds(productIds);
    }
}
