package br.com.dwnl.spicehub.catalog.infrastructure.persistence.repository;

import br.com.dwnl.spicehub.catalog.domain.model.MeasurementUnit;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.infrastructure.persistence.entity.ProductVariantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataProductVariantRepository extends JpaRepository<ProductVariantEntity, UUID> {

    List<ProductVariantEntity> findByProductId(UUID productId);

    boolean existsByProductIdAndQuantityAndMeasurementUnit(UUID productId, int quantity, MeasurementUnit measurementUnit);

    boolean existsByProductIdAndQuantityAndMeasurementUnitAndIdNot(UUID productId, int quantity, MeasurementUnit measurementUnit, UUID id);

    Optional<ProductVariantEntity> findByIdAndProductId(UUID id, UUID productId);

    @Query("""
        SELECT new br.com.dwnl.spicehub.catalog.infrastructure.persistence.repository.ProductMinimumPriceRow(
            v.productId,
            MIN(v.price)
        )
        FROM ProductVariantEntity v
        WHERE v.productId IN :productIds
        AND v.availability = :availability
        GROUP BY v.productId
        """)
    List<ProductMinimumPriceRow> findMinimumPrices(
            @Param("productIds") List<UUID> productIds,
            @Param("availability") VariantAvailability availability
    );
}
