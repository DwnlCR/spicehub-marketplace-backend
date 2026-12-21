package br.com.dwnl.spicehub.catalog.presentation.http.controller;

import br.com.dwnl.spicehub.catalog.application.usecase.*;
import br.com.dwnl.spicehub.catalog.domain.model.PageResult;
import br.com.dwnl.spicehub.catalog.domain.model.Product;
import br.com.dwnl.spicehub.catalog.domain.model.ProductSort;
import br.com.dwnl.spicehub.catalog.presentation.http.dto.CreateProductRequest;
import br.com.dwnl.spicehub.catalog.presentation.http.dto.ProductResponse;
import br.com.dwnl.spicehub.catalog.presentation.http.dto.UpdateProductRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final CreateProductUseCase createProductUseCase;
    private final GetProductUseCase getProductUseCase;
    private final ListProductsUseCase listProductsUseCase;
    private final UpdateProductUseCase updateProductUseCase;
    private final ActivateProductUseCase activateProductUseCase;
    private final DeactivateProductUseCase deactivateProductUseCase;
    private final UploadProductImageUseCase uploadProductImageUseCase;
    private final DeleteProductImageUseCase deleteProductImageUseCase;
    private final GetProductImageUseCase getProductImageUseCase;
    private final ArchiveProductUseCase archiveProductUseCase;
    private final UnarchiveProductUseCase unarchiveProductUseCase;
    private final GetMinimumAvailablePricesUseCase getMinimumAvailablePricesUseCase;

    public ProductController(CreateProductUseCase createProductUseCase, GetProductUseCase getProductUseCase, ListProductsUseCase listProductsUseCase, UpdateProductUseCase updateProductUseCase, ActivateProductUseCase activateProductUseCase, DeactivateProductUseCase deactivateProductUseCase, UploadProductImageUseCase uploadProductImageUseCase, DeleteProductImageUseCase deleteProductImageUseCase, GetProductImageUseCase getProductImageUseCase, ArchiveProductUseCase archiveProductUseCase, UnarchiveProductUseCase unarchiveProductUseCase, GetMinimumAvailablePricesUseCase getMinimumAvailablePricesUseCase) {
        this.createProductUseCase = createProductUseCase;
        this.getProductUseCase = getProductUseCase;
        this.listProductsUseCase = listProductsUseCase;
        this.updateProductUseCase = updateProductUseCase;
        this.activateProductUseCase = activateProductUseCase;
        this.deactivateProductUseCase = deactivateProductUseCase;
        this.uploadProductImageUseCase = uploadProductImageUseCase;
        this.deleteProductImageUseCase = deleteProductImageUseCase;
        this.getProductImageUseCase = getProductImageUseCase;
        this.archiveProductUseCase = archiveProductUseCase;
        this.unarchiveProductUseCase = unarchiveProductUseCase;
        this.getMinimumAvailablePricesUseCase = getMinimumAvailablePricesUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody CreateProductRequest request){
        Product product = createProductUseCase.execute(request.name(), request.description(), request.categoryId());

        return toResponse(product);
    }


    @GetMapping("/{productId}")
    public ProductResponse get(@PathVariable UUID productId) {
        Product product = getProductUseCase.execute(productId);

        Map<UUID, BigDecimal> minimumPrices = getMinimumAvailablePricesUseCase.execute(List.of(productId));

        return ProductResponse.from(product, minimumPrices.get(productId));
    }


    @GetMapping
    public PageResult<ProductResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) ProductSort sort,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size
            ){

        PageResult<Product> result = listProductsUseCase.execute(search, categoryId,sort, page, size);

        List<UUID> productIds = result.content()
                .stream().map(Product::getId).toList();

        Map<UUID, BigDecimal> minimumPrices = getMinimumAvailablePricesUseCase.execute(productIds);

        List<ProductResponse> products = result.content()
                .stream()
                .map(product -> ProductResponse.from(product, minimumPrices.get(product.getId())))
                .toList();

        return new PageResult<>(
                products,
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages(),
                result.first(),
                result.last()
        );
    }

    @PutMapping("/{productId}")
    public ProductResponse update(
            @PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request
            ){
        Product product = updateProductUseCase.execute(
                productId,
                request.name(),
                request.description(),
                request.categoryId()
        );

        return toResponse(product);
    }

    @PatchMapping("{productId}/activate")
    public ProductResponse activate(@PathVariable UUID productId){
        Product product = activateProductUseCase.execute(productId);

        return toResponse(product);
    }

    @PatchMapping("{productId}/deactivate")
    public ProductResponse deactivate(@PathVariable UUID productId){
        Product product = deactivateProductUseCase.execute(productId);

        return toResponse(product);
    }

    @PutMapping(value = "/{productId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uploadImage(@PathVariable UUID productId, @RequestPart("image") MultipartFile image) throws IOException {
        uploadProductImageUseCase.execute(productId, image.getBytes());
    }

    @DeleteMapping("/{productId}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteImage(@PathVariable UUID productId){
        deleteProductImageUseCase.execute(productId);
    }

    @GetMapping(value = "/{productId}/image", produces = "image/webp")
    public ResponseEntity<byte[]> getImage(@PathVariable UUID productId){
        return getProductImageUseCase.execute(productId)
                .map(image -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType("image/webp"))
                        .body(image))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{productId}/archive")
    public ProductResponse archive(@PathVariable UUID productId){
        Product product = archiveProductUseCase.execute(productId);

        return toResponse(product);
    }

    @PatchMapping("/{productId}/unarchive")
    public ProductResponse unarchive(@PathVariable UUID productId){
         Product product = unarchiveProductUseCase.execute(productId);

         return toResponse(product);
    }


    private ProductResponse toResponse(Product product) {
        Map<UUID, BigDecimal> minimumPrices = getMinimumAvailablePricesUseCase.execute(List.of(product.getId()));

        return ProductResponse.from(product, minimumPrices.get(product.getId()));
    }
}