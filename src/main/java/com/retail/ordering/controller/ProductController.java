package com.retail.ordering.controller;

import com.retail.ordering.dto.ApiResponse;
import com.retail.ordering.dto.ProductRequest;
import com.retail.ordering.model.Product;
import com.retail.ordering.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * REST controller for product catalog operations.
 *
 * <p>Base path: {@code /api/products}</p>
 *
 * <table border="1">
 *   <tr><th>Method</th><th>Path</th><th>Access</th><th>Description</th></tr>
 *   <tr><td>POST</td><td>/products</td><td>ADMIN</td><td>Create product</td></tr>
 *   <tr><td>GET</td><td>/products</td><td>PUBLIC</td><td>List all (paginated)</td></tr>
 *   <tr><td>GET</td><td>/products/{id}</td><td>PUBLIC</td><td>Get by ID</td></tr>
 *   <tr><td>GET</td><td>/products/search</td><td>PUBLIC</td><td>Keyword search</td></tr>
 *   <tr><td>GET</td><td>/products/category/{cat}</td><td>PUBLIC</td><td>Filter by category</td></tr>
 *   <tr><td>GET</td><td>/products/price-range</td><td>PUBLIC</td><td>Filter by price</td></tr>
 *   <tr><td>PUT</td><td>/products/{id}</td><td>ADMIN</td><td>Update product</td></tr>
 *   <tr><td>DELETE</td><td>/products/{id}</td><td>ADMIN</td><td>Soft delete</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    // ------------------------------------------------------------------ //
    //  Create
    // ------------------------------------------------------------------ //

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Product>> createProduct(
            @Valid @RequestBody ProductRequest request) {

        Product product = productService.createProduct(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Product created successfully", product));
    }

    // ------------------------------------------------------------------ //
    //  Read
    // ------------------------------------------------------------------ //

    @GetMapping
    public ResponseEntity<ApiResponse<Page<Product>>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Sort sort = direction.equalsIgnoreCase("asc")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);

        return ResponseEntity.ok(
                ApiResponse.success("Products fetched", productService.getAllProducts(pageable)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Product>> getProductById(@PathVariable String id) {
        return ResponseEntity.ok(
                ApiResponse.success("Product fetched", productService.getProductById(id)));
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<Product>>> searchProducts(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(
                "Search results", productService.searchProducts(keyword, pageable)));
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<ApiResponse<Page<Product>>> getByCategory(
            @PathVariable String category,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(
                "Products by category",
                productService.getProductsByCategory(category, pageable)));
    }

    @GetMapping("/price-range")
    public ResponseEntity<ApiResponse<Page<Product>>> getByPriceRange(
            @RequestParam BigDecimal min,
            @RequestParam BigDecimal max,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(ApiResponse.success(
                "Products in price range",
                productService.getProductsByPriceRange(min, max, pageable)));
    }

    // ------------------------------------------------------------------ //
    //  Update
    // ------------------------------------------------------------------ //

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Product>> updateProduct(
            @PathVariable String id,
            @Valid @RequestBody ProductRequest request) {

        return ResponseEntity.ok(ApiResponse.success(
                "Product updated", productService.updateProduct(id, request)));
    }

    // ------------------------------------------------------------------ //
    //  Delete
    // ------------------------------------------------------------------ //

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteProduct(@PathVariable String id) {
        productService.deleteProduct(id);
        return ResponseEntity.ok(ApiResponse.success("Product deleted", null));
    }
}
