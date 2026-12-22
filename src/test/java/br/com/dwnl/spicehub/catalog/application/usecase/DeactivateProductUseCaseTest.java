package br.com.dwnl.spicehub.catalog.application.usecase;

import br.com.dwnl.spicehub.catalog.application.exception.ProductNotFoundException;
import br.com.dwnl.spicehub.catalog.domain.exception.InvalidProductStatusTransitionException;
import br.com.dwnl.spicehub.catalog.domain.model.MeasurementUnit;
import br.com.dwnl.spicehub.catalog.domain.model.Product;
import br.com.dwnl.spicehub.catalog.domain.model.ProductStatus;
import br.com.dwnl.spicehub.catalog.domain.model.ProductVariant;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeactivateProductUseCaseTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private DeactivateProductUseCase deactivateProductUseCase;

    @Test
    void shouldDeactivateProductWithoutChangingVariantAvailability() {
        UUID categoryId = UUID.randomUUID();

        Product product = Product.create(
                "Chá Verde",
                "Chá verde natural",
                categoryId,
                "products/cha-verde.jpg"
        );

        UUID productId = product.getId();

        ProductVariant variant100g = ProductVariant.create(
                productId,
                100,
                MeasurementUnit.GRAM,
                new BigDecimal("15.90")
        );

        ProductVariant variant200g = ProductVariant.create(
                productId,
                200,
                MeasurementUnit.GRAM,
                new BigDecimal("25.90")
        );

        variant200g.markSoldOut();

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        Product result = deactivateProductUseCase.execute(productId);

        assertEquals(ProductStatus.INACTIVE, result.getStatus());
        assertEquals(VariantAvailability.AVAILABLE, variant100g.getAvailability());
        assertEquals(VariantAvailability.SOLD_OUT, variant200g.getAvailability());

        verify(productRepository).findById(productId);
        verify(productRepository).save(product);
    }

    @Test
    void shouldThrowWhenProductDoesNotExist() {
        UUID productId = UUID.randomUUID();

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                ProductNotFoundException.class,
                () -> deactivateProductUseCase.execute(productId)
        );

        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
    }

    @Test
    void shouldRejectDeactivatingArchivedProduct() {
        Product product = Product.create(
                "Chá Verde",
                "Chá verde natural",
                UUID.randomUUID(),
                null
        );

        product.archive();

        when(productRepository.findById(product.getId()))
                .thenReturn(Optional.of(product));

        assertThrows(
                InvalidProductStatusTransitionException.class,
                () -> deactivateProductUseCase.execute(product.getId())
        );

        assertEquals(ProductStatus.ARCHIVED, product.getStatus());

        verify(productRepository, never()).save(any());
    }
}
