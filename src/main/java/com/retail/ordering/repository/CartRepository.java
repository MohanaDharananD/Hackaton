package com.retail.ordering.repository;

import com.retail.ordering.model.Cart;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * MongoDB repository for {@link Cart} documents.
 *
 * <p>Each user owns at most one cart.  The unique index on {@code userId}
 * is defined on the model; this repository provides the lookup and
 * existence check operations needed by {@link com.retail.ordering.service.CartService}.</p>
 */
@Repository
public interface CartRepository extends MongoRepository<Cart, String> {

    /**
     * Retrieves the cart belonging to a specific user.
     *
     * @param userId the user's MongoDB document ID
     * @return an {@link Optional} containing the cart, or empty if none exists
     */
    Optional<Cart> findByUserId(String userId);

    /**
     * Deletes the cart associated with a given user.
     * Typically called after an order is successfully placed.
     *
     * @param userId the user's MongoDB document ID
     */
    void deleteByUserId(String userId);

    /**
     * Checks whether a cart already exists for the given user.
     *
     * @param userId the user's MongoDB document ID
     * @return {@code true} if a cart exists
     */
    boolean existsByUserId(String userId);
}
