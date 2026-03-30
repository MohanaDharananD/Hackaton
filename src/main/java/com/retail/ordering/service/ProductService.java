package com.retail.ordering.service;

import com.retail.ordering.dto.ProductRequest;
import com.retail.ordering.exception.CustomException;
import com.retail.ordering.model.Product;
import com.retail.ordering.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Business logic for the product catalog.
 *
 * <p>Handles CRUD operations, category filtering, keyword search,
 * and price-range queries. Stock deduction during order placement
 * is intentionally coordinated by {@link OrderService} to keep
 * inventory management in a single transaction boundary.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    // ------------------------------------------------------------------ //
    //  Create
    // ------------------------------------------------------------------ //

    /**
     * Creates a new product in the catalog.
     *
     * @param request validated product payload
     * @return the persisted {@link Product} document
     * @throws CustomException if a product with the same name already exists
     */
    public Product createProduct(ProductRequest request) {
        if (productRepository.existsByNameIgnoreCase(request.getName())) {
            throw CustomException.conflict("Product already exists: " + request.getName());
        }

        Product product = Product.builder()
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .category(request.getCategory())
                .imageUrl(request.getImageUrl())
                .stockQuantity(request.getStockQuantity())
                .averageRating(0.0)
                .reviewCount(0)
                .active(true)
                .build();

        Product saved = productRepository.save(product);
        log.info("Product created: {} [{}]", saved.getName(), saved.getId());
        return saved;
    }

    // ------------------------------------------------------------------ //
    //  Read
    // ------------------------------------------------------------------ //

    /**
     * Returns a single product by its ID.
     *
     * @throws CustomException (404) if not found or inactive
     */
    public Product getProductById(String id) {
        return productRepository.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> CustomException.notFound("Product", id));
    }

    /**
     * Returns all active products (paginated).
     */
    public Page<Product> getAllProducts(Pageable pageable) {
        return productRepository.findByActiveTrue(pageable);
    }

    /**
     * Returns active products filtered by category (paginated).
     */
    public Page<Product> getProductsByCategory(String category, Pageable pageable) {
        return productRepository.findByCategoryAndActiveTrue(category, pageable);
    }

    /**
     * Performs a full-text keyword search across product name and description.
     */
    public Page<Product> searchProducts(String keyword, Pageable pageable) {
        return productRepository.searchByKeyword(keyword, pageable);
    }

    /**
     * Filters products by price range (paginated).
     */
    public Page<Product> getProductsByPriceRange(
            BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable) {
        return productRepository.findByPriceBetweenAndActiveTrue(minPrice, maxPrice, pageable);
    }

    // ------------------------------------------------------------------ //
    //  Update
    // ------------------------------------------------------------------ //

    /**
     * Updates an existing product's fields.
     *
     * @param id      the product's MongoDB document ID
     * @param request updated product payload
     * @return the updated {@link Product}
     * @throws CustomException (404) if the product is not found
     */
    public Product updateProduct(String id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> CustomException.notFound("Product", id));

        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setCategory(request.getCategory());
        product.setImageUrl(request.getImageUrl());
        product.setStockQuantity(request.getStockQuantity());

        Product updated = productRepository.save(product);
        log.info("Product updated: {}", updated.getId());
        return updated;
    }

    // ------------------------------------------------------------------ //
    //  Delete (soft)
    // ------------------------------------------------------------------ //

    /**
     * Soft-deletes a product by marking it inactive.
     * Preserves historical order data that references this product.
     *
     * @param id the product's MongoDB document ID
     * @throws CustomException (404) if the product is not found
     */
    public void deleteProduct(String id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> CustomException.notFound("Product", id));

        product.setActive(false);
        productRepository.save(product);
        log.info("Product soft-deleted: {}", id);
    }

    // ------------------------------------------------------------------ //
    //  Internal helpers (used by OrderService)
    // ------------------------------------------------------------------ //

    /**
     * Deducts stock after a successful order. Called within an order placement flow.
     *
     * @param productId the product whose stock to reduce
     * @param quantity  the amount to deduct
     * @throws CustomException if stock is insufficient
     */
    public void deductStock(String productId, int quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> CustomException.notFound("Product", productId));

        if (product.getStockQuantity() < quantity) {
            throw CustomException.insufficientStock(product.getName(), product.getStockQuantity());
        }

        product.setStockQuantity(product.getStockQuantity() - quantity);
        productRepository.save(product);
    }
}
