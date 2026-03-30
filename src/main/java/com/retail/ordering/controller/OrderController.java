package com.retail.ordering.controller;

import com.retail.ordering.dto.ApiResponse;
import com.retail.ordering.dto.OrderRequest;
import com.retail.ordering.model.Order;
import com.retail.ordering.repository.UserRepository;
import com.retail.ordering.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for order placement and lifecycle management.
 *
 * <p>Base path: {@code /api/orders}</p>
 *
 * <table border="1">
 *   <tr><th>Method</th><th>Path</th><th>Access</th><th>Description</th></tr>
 *   <tr><td>POST</td><td>/orders</td><td>USER</td><td>Place a new order</td></tr>
 *   <tr><td>GET</td><td>/orders</td><td>USER</td><td>Order history (paginated)</td></tr>
 *   <tr><td>GET</td><td>/orders/{id}</td><td>USER</td><td>Get order by ID</td></tr>
 *   <tr><td>POST</td><td>/orders/{id}/cancel</td><td>USER</td><td>Cancel order</td></tr>
 *   <tr><td>PATCH</td><td>/orders/{id}/status</td><td>ADMIN</td><td>Update order status</td></tr>
 * </table>
 */
@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserRepository userRepository;

    // ------------------------------------------------------------------ //
    //  Place Order
    // ------------------------------------------------------------------ //

    /**
     * Places a new order for the authenticated user.
     *
     * <p>Validates stock availability, snapshots prices,
     * deducts inventory, then clears the user's cart.</p>
     *
     * @param request validated order payload (items + shipping address + payment)
     * @return 201 Created with the persisted order document
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Order>> placeOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody OrderRequest request) {

        String userId = resolveUserId(userDetails);
        Order order = orderService.placeOrder(userId, request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success("Order placed successfully", order));
    }

    // ------------------------------------------------------------------ //
    //  Order History
    // ------------------------------------------------------------------ //

    /**
     * Returns the authenticated user's order history, newest first.
     *
     * @param page page index (0-based)
     * @param size page size
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<Order>>> getOrderHistory(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        String userId = resolveUserId(userDetails);
        Pageable pageable = PageRequest.of(page, size);
        Page<Order> orders = orderService.getOrderHistory(userId, pageable);
        return ResponseEntity.ok(ApiResponse.success("Order history fetched", orders));
    }

    // ------------------------------------------------------------------ //
    //  Get Single Order
    // ------------------------------------------------------------------ //

    /**
     * Returns a single order by ID, ensuring it belongs to the requesting user.
     *
     * @param id the order's MongoDB document ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Order>> getOrderById(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id) {

        String userId = resolveUserId(userDetails);
        Order order = orderService.getOrderById(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Order fetched", order));
    }

    // ------------------------------------------------------------------ //
    //  Cancel Order
    // ------------------------------------------------------------------ //

    /**
     * Cancels an order. Only PENDING or CONFIRMED orders may be cancelled.
     * Restores stock for all items in the cancelled order.
     *
     * @param id the order's MongoDB document ID
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Order>> cancelOrder(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String id) {

        String userId = resolveUserId(userDetails);
        Order cancelled = orderService.cancelOrder(id, userId);
        return ResponseEntity.ok(ApiResponse.success("Order cancelled", cancelled));
    }

    // ------------------------------------------------------------------ //
    //  Update Order Status (Admin)
    // ------------------------------------------------------------------ //

    /**
     * Updates the lifecycle status of any order. Admin-only.
     *
     * @param id     the order's MongoDB document ID
     * @param status the target status string (e.g. CONFIRMED, SHIPPED, DELIVERED)
     */
    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Order>> updateOrderStatus(
            @PathVariable String id,
            @RequestParam String status) {

        Order.OrderStatus newStatus;
        try {
            newStatus = Order.OrderStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Invalid order status: " + status));
        }

        Order updated = orderService.updateOrderStatus(id, newStatus);
        return ResponseEntity.ok(ApiResponse.success("Order status updated", updated));
    }

    // ------------------------------------------------------------------ //
    //  Helper
    // ------------------------------------------------------------------ //

    private String resolveUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.retail.ordering.exception.CustomException(
                        "Authenticated user not found", org.springframework.http.HttpStatus.UNAUTHORIZED))
                .getId();
    }
}
