package com.retail.ordering.service;

import com.retail.ordering.dto.OrderRequest;
import com.retail.ordering.exception.CustomException;
import com.retail.ordering.model.Order;
import com.retail.ordering.model.Product;
import com.retail.ordering.repository.OrderRepository;
import com.retail.ordering.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for order placement and lifetime management.
 *
 * <p>Placement flow:
 * <ol>
 *   <li>Validate every requested product exists and is active.</li>
 *   <li>Check stock availability for all items atomically.</li>
 *   <li>Snapshot product prices into embedded {@link Order.OrderItem} records.</li>
 *   <li>Deduct stock via {@link ProductService}.</li>
 *   <li>Persist the order and clear the user's cart.</li>
 * </ol>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final ProductService productService;
    private final CartService cartService;

    // ------------------------------------------------------------------ //
    //  Place Order
    // ------------------------------------------------------------------ //

    /**
     * Places a new order for the authenticated user.
     *
     * @param userId  the authenticated user's ID
     * @param request validated order payload (items + shipping address)
     * @return the persisted {@link Order} document
     * @throws CustomException if any product is unavailable or stock is insufficient
     */
    public Order placeOrder(String userId, OrderRequest request) {

        // 1. Build order items & validate stock
        List<Order.OrderItem> orderItems = request.getItems().stream()
                .map(itemReq -> {
                    Product product = productRepository.findById(itemReq.getProductId())
                            .filter(Product::isActive)
                            .orElseThrow(() -> CustomException.notFound("Product", itemReq.getProductId()));

                    if (product.getStockQuantity() < itemReq.getQuantity()) {
                        throw CustomException.insufficientStock(product.getName(), product.getStockQuantity());
                    }

                    BigDecimal subtotal = product.getPrice()
                            .multiply(BigDecimal.valueOf(itemReq.getQuantity()));

                    return Order.OrderItem.builder()
                            .productId(product.getId())
                            .productName(product.getName())
                            .unitPrice(product.getPrice())
                            .quantity(itemReq.getQuantity())
                            .subtotal(subtotal)
                            .build();
                })
                .collect(Collectors.toList());

        // 2. Compute total
        BigDecimal totalAmount = orderItems.stream()
                .map(Order.OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 3. Map shipping address
        OrderRequest.ShippingAddressRequest addrReq = request.getShippingAddress();
        Order.ShippingAddress shippingAddress = Order.ShippingAddress.builder()
                .fullName(addrReq.getFullName())
                .addressLine1(addrReq.getAddressLine1())
                .addressLine2(addrReq.getAddressLine2())
                .city(addrReq.getCity())
                .state(addrReq.getState())
                .postalCode(addrReq.getPostalCode())
                .country(addrReq.getCountry())
                .phone(addrReq.getPhone())
                .build();

        // 4. Persist order
        Order order = Order.builder()
                .userId(userId)
                .items(orderItems)
                .totalAmount(totalAmount)
                .status(Order.OrderStatus.PENDING)
                .shippingAddress(shippingAddress)
                .paymentMethod(request.getPaymentMethod())
                .build();

        Order savedOrder = orderRepository.save(order);

        // 5. Deduct stock for each item
        request.getItems().forEach(itemReq ->
                productService.deductStock(itemReq.getProductId(), itemReq.getQuantity()));

        // 6. Clear user's cart after successful placement
        cartService.clearCart(userId);

        log.info("Order placed: {} for user: {}", savedOrder.getId(), userId);
        return savedOrder;
    }

    // ------------------------------------------------------------------ //
    //  Read
    // ------------------------------------------------------------------ //

    /**
     * Returns a single order, verifying that it belongs to the requesting user.
     *
     * @param orderId the order's MongoDB ID
     * @param userId  the authenticated user's ID
     * @return matching {@link Order}
     * @throws CustomException (404) if not found or ownership mismatch
     */
    public Order getOrderById(String orderId, String userId) {
        return orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> CustomException.notFound("Order", orderId));
    }

    /**
     * Returns all orders placed by the authenticated user, newest first (paginated).
     *
     * @param userId   the authenticated user's ID
     * @param pageable pagination and sort parameters
     * @return page of {@link Order} documents
     */
    public Page<Order> getOrderHistory(String userId, Pageable pageable) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
    }

    // ------------------------------------------------------------------ //
    //  Status Management (Admin)
    // ------------------------------------------------------------------ //

    /**
     * Updates the lifecycle status of an order. Admin-only operation.
     *
     * @param orderId   the order's MongoDB ID
     * @param newStatus the target {@link Order.OrderStatus}
     * @return updated {@link Order}
     * @throws CustomException if the order is not found or the transition is invalid
     */
    public Order updateOrderStatus(String orderId, Order.OrderStatus newStatus) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> CustomException.notFound("Order", orderId));

        validateStatusTransition(order.getStatus(), newStatus);
        order.setStatus(newStatus);

        Order updated = orderRepository.save(order);
        log.info("Order {} status changed: {} → {}", orderId, order.getStatus(), newStatus);
        return updated;
    }

    /**
     * Cancels an order. Only PENDING or CONFIRMED orders may be cancelled.
     *
     * @param orderId the order's MongoDB ID
     * @param userId  the authenticated user's ID (ownership check)
     * @return cancelled {@link Order}
     */
    public Order cancelOrder(String orderId, String userId) {
        Order order = orderRepository.findByIdAndUserId(orderId, userId)
                .orElseThrow(() -> CustomException.notFound("Order", orderId));

        if (order.getStatus() != Order.OrderStatus.PENDING
                && order.getStatus() != Order.OrderStatus.CONFIRMED) {
            throw CustomException.badRequest(
                    "Cannot cancel order in status: " + order.getStatus());
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        Order cancelled = orderRepository.save(order);

        // Restore stock for each cancelled item
        order.getItems().forEach(item -> {
            Product product = productRepository.findById(item.getProductId()).orElse(null);
            if (product != null) {
                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
                productRepository.save(product);
            }
        });

        log.info("Order {} cancelled by user {}", orderId, userId);
        return cancelled;
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    /** Validates a lifecycle status transition to prevent illegal state changes. */
    private void validateStatusTransition(Order.OrderStatus current, Order.OrderStatus next) {
        if (current == Order.OrderStatus.DELIVERED
                || current == Order.OrderStatus.CANCELLED
                || current == Order.OrderStatus.REFUNDED) {
            throw CustomException.badRequest(
                    "Cannot change status of a " + current + " order");
        }
    }
}
