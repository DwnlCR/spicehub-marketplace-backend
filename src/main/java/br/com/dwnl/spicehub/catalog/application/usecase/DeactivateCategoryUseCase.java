package br.com.dwnl.spicehub.catalog.application.usecase;

import br.com.dwnl.spicehub.catalog.application.exception.CategoryNotFoundException;
import br.com.dwnl.spicehub.catalog.domain.model.Category;
import br.com.dwnl.spicehub.catalog.domain.model.Product;
import br.com.dwnl.spicehub.catalog.domain.model.ProductStatus;
import br.com.dwnl.spicehub.catalog.domain.repository.CategoryRepository;
import br.com.dwnl.spicehub.catalog.domain.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class DeactivateCategoryUseCase {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final DeactivateProductUseCase deactivateProductUseCase;

    public DeactivateCategoryUseCase(CategoryRepository categoryRepository, ProductRepository productRepository, DeactivateProductUseCase deactivateProductUseCase) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.deactivateProductUseCase = deactivateProductUseCase;
    }

    @Transactional
    public Category execute(UUID categoryId){
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));

        category.deactivate();

        List<Product> products = productRepository.findByCategoryId(categoryId);

        for(Product product: products){
            if (product.getStatus() != ProductStatus.ARCHIVED){
                deactivateProductUseCase.execute(product.getId());
            }
        }

        return categoryRepository.save(category);
    }
}
