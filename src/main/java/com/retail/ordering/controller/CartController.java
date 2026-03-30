package com.retail.ordering.controller;

import com.retail.ordering.dto.ApiResponse;
import com.retail.ordering.dto.CartItemRequest;
import com.retail.ordering.model.Cart;
import com.retail.ordering.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.retail.ordering.repository.UserRepository;

/**
 * REST controller for shopping cart operations.
 *
 * <p>Base path: {@code /api/cart}</p>
 *
 * <table border="1">
 *   <tr><th>Method</th><th>Path</th><th>Description</th></tr>
 *   <tr><td>GET</td><td>/cart</td><td>Get authenticated user's cart</td></tr>
 *   <tr><td>POST</td><td>/cart/items</td><td>Add item (or increment qty)</td></tr>
 *   <tr><td>PUT</td><td>/cart/items/{productId}</td><td>Set item quantity</td></tr>
 *   <tr><td>DELETE</td><td>/cart/items/{productId}</td><td>Remove a single item</td></tr>
 *   <tr><td>DELETE</td><td>/cart</td><td>Clear entire cart</td></tr>
 * </table>
 *
 * <p>All endpoints are protected — a valid JWT is required.
 * The user's identity is resolved from the Spring Security context.</p>
 */
@RestController
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final UserRepository userRepository;

    // ------------------------------------------------------------------ //
    //  Retrieve
    // ------------------------------------------------------------------ //

    /**
     * Returns the authenticated user's current cart (empty cart if none exists).
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Cart>> getCart(
            @AuthenticationPrincipal UserDetails userDetails) {

        String userId = resolveUserId(userDetails);
        Cart cart = cartService.getCartByUserId(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart fetched", cart));
    }

    // ------------------------------------------------------------------ //
    //  Add Item
    // ------------------------------------------------------------------ //

    /**
     * Adds a product to the cart, or increments its quantity if already present.
     *
     * @param request contains productId and quantity (≥ 1)
     */
    @PostMapping("/items")
    public ResponseEntity<ApiResponse<Cart>> addItem(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CartItemRequest request) {

        String userId = resolveUserId(userDetails);
        Cart cart = cartService.addItemToCart(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Item added to cart", cart));
    }

    // ------------------------------------------------------------------ //
    //  Update Item Quantity
    // ------------------------------------------------------------------ //

    /**
     * Sets the absolute quantity of an existing cart item.
     *
     * @param productId the product whose quantity to update
     * @param quantity  new quantity (passed as a query parameter; must be ≥ 1)
     */
    @PutMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<Cart>> updateItemQuantity(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String productId,
            @RequestParam int quantity) {

        if (quantity < 1) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Quantity must be at least 1"));
        }

        String userId = resolveUserId(userDetails);
        Cart cart = cartService.updateItemQuantity(userId, productId, quantity);
        return ResponseEntity.ok(ApiResponse.success("Cart item updated", cart));
    }

    // ------------------------------------------------------------------ //
    //  Remove Item
    // ------------------------------------------------------------------ //

    /**
     * Removes a single product line from the cart.
     *
     * @param productId the product to remove
     */
    @DeleteMapping("/items/{productId}")
    public ResponseEntity<ApiResponse<Cart>> removeItem(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable String productId) {

        String userId = resolveUserId(userDetails);
        Cart cart = cartService.removeItemFromCart(userId, productId);
        return ResponseEntity.ok(ApiResponse.success("Item removed from cart", cart));
    }

    // ------------------------------------------------------------------ //
    //  Clear Cart
    // ------------------------------------------------------------------ //

    /**
     * Removes all items and deletes the cart document entirely.
     */
    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart(
            @AuthenticationPrincipal UserDetails userDetails) {

        String userId = resolveUserId(userDetails);
        cartService.clearCart(userId);
        return ResponseEntity.ok(ApiResponse.success("Cart cleared", null));
    }

    // ------------------------------------------------------------------ //
    //  Helper
    // ------------------------------------------------------------------ //

    /**
     * Resolves the authenticated user's MongoDB document ID from their email
     * stored in the JWT subject claim.
     */
    private String resolveUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new com.retail.ordering.exception.CustomException(
                        "Authenticated user not found", org.springframework.http.HttpStatus.UNAUTHORIZED))
                .getId();
    }
}
