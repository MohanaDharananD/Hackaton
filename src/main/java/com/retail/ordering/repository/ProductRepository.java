package com.retail.ordering.repository;

import com.retail.ordering.model.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

/**
 * MongoDB repository for {@link Product} documents.
 *
 * <p>Provides pagination, category filtering, keyword search, and
 * price-range queries on top of the standard CRUD operations from
 * {@link MongoRepository}.</p>
 */
@Repository
public interface ProductRepository extends MongoRepository<Product, String> {

    /**
     * Returns all active products in a given category (paginated).
     */
    Page<Product> findByCategoryAndActiveTrue(String category, Pageable pageable);

    /**
     * Full-text search on product name and description.
     */
    @Query("{ $text: { $search: ?0 }, 'active': true }")
    Page<Product> searchByKeyword(String keyword, Pageable pageable);

    /**
     * Finds active products within a price range.
     */
    Page<Product> findByPriceBetweenAndActiveTrue(
            BigDecimal minPrice, BigDecimal maxPrice, Pageable pageable);

    /**
     * Returns all active products (paginated).
     */
    Page<Product> findByActiveTrue(Pageable pageable);

    /**
     * Finds all distinct active categories.
     */
    @Query(value = "{ 'active': true }", fields = "{ 'category': 1 }")
    List<Product> findDistinctCategories();

    /**
     * Checks whether a product with the given name already exists.
     */
    boolean existsByNameIgnoreCase(String name);
}
