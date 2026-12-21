package br.com.dwnl.spicehub.catalog.infrastructure.persistence.adapter;

import br.com.dwnl.spicehub.catalog.domain.model.MeasurementUnit;
import br.com.dwnl.spicehub.catalog.domain.model.ProductVariant;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductVariantRepository;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.entity.ProductVariantEntity;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.mapper.ProductPersistenceMapper;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.mapper.ProductVariantPersistenceMapper;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.repository.ProductMinimumPriceRow;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.repository.SpringDataProductVariantRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class JpaProductVariantRepositoryAdapter implements ProductVariantRepository {
    private final SpringDataProductVariantRepository productVariantRepository;

    public JpaProductVariantRepositoryAdapter(SpringDataProductVariantRepository productVariantRepository) {
        this.productVariantRepository = productVariantRepository;
    }

    @Override
    public ProductVariant save(ProductVariant productVariant) {
        ProductVariantEntity entity = ProductVariantPersistenceMapper.toEntity(productVariant);

        ProductVariantEntity saved = productVariantRepository.save(entity);

        return ProductVariantPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<ProductVariant> findById(UUID id) {
        return productVariantRepository.findById(id)
                .map(ProductVariantPersistenceMapper::toDomain);
    }

    @Override
    public List<ProductVariant> findByProductId(UUID productId) {
        return productVariantRepository.findByProductId(productId)
                .stream()
                .map(ProductVariantPersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public boolean existsByProductIdAndQuantityAndMeasurementUnit(UUID productId, int quantity, MeasurementUnit measurementUnit) {
        return productVariantRepository.existsByProductIdAndQuantityAndMeasurementUnit(productId, quantity, measurementUnit);
    }

    @Override
    public boolean existsByProductIdAndQuantityAndMeasurementUnitAndIdNot(UUID productId, int quantity, MeasurementUnit measurementUnit, UUID id) {
        return productVariantRepository.existsByProductIdAndQuantityAndMeasurementUnitAndIdNot(productId, quantity, measurementUnit, id);
    }

    @Override
    public Optional<ProductVariant> findByIdAndProductId(UUID id, UUID productId) {
        return productVariantRepository.findByIdAndProductId(id, productId)
                .map(ProductVariantPersistenceMapper::toDomain);
    }

    @Override
    public Map<UUID, BigDecimal> findMinimumAvailablePricesByProductIds(List<UUID> productIds) {
        if(productIds.isEmpty()){
            return Map.of();
        }

        return productVariantRepository.findMinimumPrices(productIds, VariantAvailability.AVAILABLE)
                .stream().collect(Collectors.toMap(ProductMinimumPriceRow::productId, ProductMinimumPriceRow::minPrice));
    }
}
