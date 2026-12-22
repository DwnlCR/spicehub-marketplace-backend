package br.com.dwnl.spicehub.catalog.presentation.http;

import br.com.dwnl.spicehub.catalog.domain.model.Category;
import br.com.dwnl.spicehub.catalog.domain.model.MeasurementUnit;
import br.com.dwnl.spicehub.catalog.domain.model.Product;
import br.com.dwnl.spicehub.catalog.domain.model.ProductStatus;
import br.com.dwnl.spicehub.catalog.domain.model.ProductVariant;
import br.com.dwnl.spicehub.catalog.domain.model.VariantAvailability;
import br.com.dwnl.spicehub.catalog.domain.repository.CategoryRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductVariantRepository;
import br.com.dwnl.spicehub.config.PostgresTestContainerConfig;
import br.com.dwnl.spicehub.config.RedisTestContainerConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import({
        PostgresTestContainerConfig.class,
        RedisTestContainerConfig.class
})
class CategoryControllerIntegrationTest {

    private final MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private ProductVariantRepository productVariantRepository;

    @Autowired
    CategoryControllerIntegrationTest(MockMvc mockMvc) {
        this.mockMvc = mockMvc;
    }

    @Test
    void shouldAllowPublicAccessToCategoryList() throws Exception {
        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ));
    }

    @Test
    void shouldRejectCategoryCreationWithoutAuthentication() throws Exception {
        mockMvc.perform(post("/categories")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Chás"
                            }
                            """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectCategoryCreationForUser() throws Exception {
        mockMvc.perform(post("/categories")
                        .with(jwt().authorities(() -> "ROLE_USER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Chás"
                            }
                            """))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldCreateCategoryForAdmin() throws Exception {
        String categoryName =
                "Integration Category " + UUID.randomUUID();

        mockMvc.perform(post("/categories")
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "%s"
                            }
                            """.formatted(categoryName)))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value(categoryName))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void shouldRejectInvalidCategoryNameForAdmin() throws Exception {
        mockMvc.perform(post("/categories")
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": ""
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void shouldDeactivateCategoryWithMixedProductStatuses() throws Exception {
        Category category = createCategory();

        Product activeProduct = createProduct(
                category.getId(),
                ProductStatus.ACTIVE
        );

        Product inactiveProduct = createProduct(
                category.getId(),
                ProductStatus.INACTIVE
        );

        Product archivedProduct = createProduct(
                category.getId(),
                ProductStatus.ARCHIVED
        );

        ProductVariant availableVariant = createVariant(
                activeProduct.getId(),
                50
        );

        ProductVariant soldOutVariant = createVariant(
                activeProduct.getId(),
                100
        );

        soldOutVariant.markSoldOut();
        productVariantRepository.save(soldOutVariant);

        ProductVariant inactiveVariant = createVariant(
                inactiveProduct.getId(),
                150
        );

        ProductVariant archivedVariant = createVariant(
                archivedProduct.getId(),
                250
        );

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        assertFalse(
                categoryRepository.findById(category.getId())
                        .orElseThrow()
                        .isActive()
        );

        assertProductStatus(activeProduct.getId(), ProductStatus.INACTIVE);
        assertProductStatus(inactiveProduct.getId(), ProductStatus.INACTIVE);
        assertProductStatus(archivedProduct.getId(), ProductStatus.ARCHIVED);

        assertVariantAvailability(
                availableVariant.getId(),
                VariantAvailability.AVAILABLE
        );

        assertVariantAvailability(
                soldOutVariant.getId(),
                VariantAvailability.SOLD_OUT
        );

        assertVariantAvailability(
                inactiveVariant.getId(),
                VariantAvailability.AVAILABLE
        );

        assertVariantAvailability(
                archivedVariant.getId(),
                VariantAvailability.AVAILABLE
        );
    }

    @Test
    void shouldDeactivateCategoryWithoutProducts() throws Exception {
        Category category = createCategory();

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        Category updatedCategory = categoryRepository
                .findById(category.getId())
                .orElseThrow();

        assertFalse(updatedCategory.isActive());
    }

    @Test
    void shouldDeactivateCategoryWithOnlyArchivedProducts() throws Exception {
        Category category = createCategory();

        Product archivedProduct = createProduct(
                category.getId(),
                ProductStatus.ARCHIVED
        );

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        assertFalse(
                categoryRepository.findById(category.getId())
                        .orElseThrow()
                        .isActive()
        );

        assertProductStatus(
                archivedProduct.getId(),
                ProductStatus.ARCHIVED
        );
    }

    @Test
    void shouldNotReactivateProductsWhenCategoryIsActivated() throws Exception {
        Category category = createCategory();

        Product product = createProduct(
                category.getId(),
                ProductStatus.ACTIVE
        );

        ProductVariant variant = createVariant(
                product.getId(),
                50
        );

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(patch(
                        "/categories/{categoryId}/activate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        Category updatedCategory = categoryRepository
                .findById(category.getId())
                .orElseThrow();

        assertTrue(updatedCategory.isActive());

        assertProductStatus(product.getId(), ProductStatus.INACTIVE);

        assertVariantAvailability(
                variant.getId(),
                VariantAvailability.AVAILABLE
        );
    }

    @Test
    void shouldAllowDeactivatingCategoryMultipleTimes() throws Exception {
        Category category = createCategory();

        Product product = createProduct(
                category.getId(),
                ProductStatus.ACTIVE
        );

        for (int attempt = 0; attempt < 2; attempt++) {
            mockMvc.perform(patch(
                            "/categories/{categoryId}/deactivate",
                            category.getId()
                    )
                            .with(jwt().authorities(() -> "ROLE_ADMIN"))
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(false));
        }

        assertFalse(
                categoryRepository.findById(category.getId())
                        .orElseThrow()
                        .isActive()
        );

        assertProductStatus(product.getId(), ProductStatus.INACTIVE);
    }

    @Test
    void shouldReturnNotFoundWhenDeactivatingNonexistentCategory()
            throws Exception {

        UUID categoryId = UUID.randomUUID();

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        categoryId
                )
                        .with(jwt().authorities(() -> "ROLE_ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void shouldRejectCategoryDeactivationWithoutAdminRole() throws Exception {
        Category category = createCategory();

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(patch(
                        "/categories/{categoryId}/deactivate",
                        category.getId()
                )
                        .with(jwt().authorities(() -> "ROLE_USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        assertTrue(
                categoryRepository.findById(category.getId())
                        .orElseThrow()
                        .isActive()
        );
    }

    private Category createCategory() {
        Category category = Category.create(
                "Integration Category " + UUID.randomUUID()
        );

        return categoryRepository.save(category);
    }

    private Product createProduct(UUID categoryId, ProductStatus status) {
        Product product = Product.create(
                "Integration Product " + UUID.randomUUID(),
                "Integration product",
                categoryId,
                null
        );

        if (status == ProductStatus.INACTIVE) {
            product.deactivate();
        } else if (status == ProductStatus.ARCHIVED) {
            product.archive();
        }

        return productRepository.save(product);
    }

    private ProductVariant createVariant(UUID productId, int quantity) {
        ProductVariant variant = ProductVariant.create(
                productId,
                quantity,
                MeasurementUnit.GRAM,
                new BigDecimal("10.00")
        );

        return productVariantRepository.save(variant);
    }

    private void assertProductStatus(UUID productId, ProductStatus expected) {
        Product product = productRepository.findById(productId)
                .orElseThrow();

        assertEquals(expected, product.getStatus());
    }

    private void assertVariantAvailability(
            UUID variantId,
            VariantAvailability expected
    ) {
        ProductVariant variant = productVariantRepository.findById(variantId)
                .orElseThrow();

        assertEquals(expected, variant.getAvailability());
    }
}
