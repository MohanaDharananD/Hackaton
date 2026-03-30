package com.retail.ordering.repository;

import com.retail.ordering.model.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * MongoDB repository for {@link Order} documents.
 *
 * <p>Exposes user-scoped order history, status filtering, and date-range
 * queries for admin reporting purposes.</p>
 */
@Repository
public interface OrderRepository extends MongoRepository<Order, String> {

    /**
     * Returns all orders placed by a specific user, newest first (paginated).
     */
    Page<Order> findByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);

    /**
     * Retrieves a specific order by ID (validates ownership before exposing to caller).
     */
    Optional<Order> findByIdAndUserId(String id, String userId);

    /**
     * Returns orders filtered by status (admin use).
     */
    Page<Order> findByStatus(Order.OrderStatus status, Pageable pageable);

    /**
     * Finds orders created within a date range (admin reporting).
     */
    List<Order> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    /**
     * Counts orders belonging to a specific user.
     */
    long countByUserId(String userId);
}
