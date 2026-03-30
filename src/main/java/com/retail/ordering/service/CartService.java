package com.retail.ordering.service;

import com.retail.ordering.dto.CartItemRequest;
import com.retail.ordering.exception.CustomException;
import com.retail.ordering.model.Cart;
import com.retail.ordering.model.Product;
import com.retail.ordering.repository.CartRepository;
import com.retail.ordering.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Optional;

/**
 * Business logic for shopping cart operations.
 *
 * <p>Each user has at most one cart document in MongoDB (enforced by the
 * unique index on {@code userId}). Items are embedded within the cart
 * document to keep reads to a single query.</p>
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Lazily create a cart if none exists for the user.</li>
 *   <li>Add, update quantity, and remove individual items.</li>
 *   <li>Recompute the total price after every mutation.</li>
 *   <li>Clear the entire cart (called by {@link OrderService} post-checkout).</li>
 * </ul>
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    // ------------------------------------------------------------------ //
    //  Retrieve
    // ------------------------------------------------------------------ //

    /**
     * Returns the cart for the authenticated user, creating an empty one if needed.
     *
     * @param userId the authenticated user's ID
     * @return the user's {@link Cart}
     */
    public Cart getCartByUserId(String userId) {
        return cartRepository.findByUserId(userId)
                .orElseGet(() -> createEmptyCart(userId));
    }

    // ------------------------------------------------------------------ //
    //  Add / Update Item
    // ------------------------------------------------------------------ //

    /**
     * Adds a product to the cart or increments its quantity if already present.
     *
     * @param userId  the authenticated user's ID
     * @param request contains productId and desired quantity
     * @return updated {@link Cart}
     * @throws CustomException if the product is not found or out of stock
     */
    public Cart addItemToCart(String userId, CartItemRequest request) {
        Product product = productRepository.findById(request.getProductId())
                .filter(Product::isActive)
                .orElseThrow(() -> CustomException.notFound("Product", request.getProductId()));

        if (product.getStockQuantity() < request.getQuantity()) {
            throw CustomException.insufficientStock(product.getName(), product.getStockQuantity());
        }

        Cart cart = cartRepository.findByUserId(userId)
                .orElseGet(() -> createEmptyCart(userId));

        Optional<Cart.CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(request.getProductId()))
                .findFirst();

        if (existingItem.isPresent()) {
            // Update quantity
            existingItem.get().setQuantity(existingItem.get().getQuantity() + request.getQuantity());
        } else {
            // Add new line item
            Cart.CartItem newItem = Cart.CartItem.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .unitPrice(product.getPrice())
                    .quantity(request.getQuantity())
                    .imageUrl(product.getImageUrl())
                    .build();
            cart.getItems().add(newItem);
        }

        recalculateTotal(cart);
        Cart saved = cartRepository.save(cart);
        log.debug("Item added to cart for user {}: product={}", userId, product.getId());
        return saved;
    }

    // ------------------------------------------------------------------ //
    //  Update Quantity
    // ------------------------------------------------------------------ //

    /**
     * Sets the quantity of an existing cart item to an exact value.
     *
     * @param userId    the authenticated user's ID
     * @param productId the product whose quantity to update
     * @param quantity  the new absolute quantity (must be ≥ 1)
     * @return updated {@link Cart}
     * @throws CustomException if the item is not in the cart
     */
    public Cart updateItemQuantity(String userId, String productId, int quantity) {
        Cart cart = getCartByUserId(userId);

        Cart.CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> CustomException.badRequest(
                        "Product " + productId + " is not in the cart"));

        item.setQuantity(quantity);
        recalculateTotal(cart);
        return cartRepository.save(cart);
    }

    // ------------------------------------------------------------------ //
    //  Remove Item
    // ------------------------------------------------------------------ //

    /**
     * Removes a single product from the cart.
     *
     * @param userId    the authenticated user's ID
     * @param productId the product to remove
     * @return updated {@link Cart}
     */
    public Cart removeItemFromCart(String userId, String productId) {
        Cart cart = getCartByUserId(userId);
        cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        recalculateTotal(cart);
        return cartRepository.save(cart);
    }

    // ------------------------------------------------------------------ //
    //  Clear Cart
    // ------------------------------------------------------------------ //

    /**
     * Removes all items from the cart. Called after a successful order placement.
     *
     * @param userId the authenticated user's ID
     */
    public void clearCart(String userId) {
        cartRepository.deleteByUserId(userId);
        log.info("Cart cleared for user: {}", userId);
    }

    // ------------------------------------------------------------------ //
    //  Internal Helpers
    // ------------------------------------------------------------------ //

    private Cart createEmptyCart(String userId) {
        return Cart.builder()
                .userId(userId)
                .items(new ArrayList<>())
                .totalPrice(BigDecimal.ZERO)
                .build();
    }

    private void recalculateTotal(Cart cart) {
        BigDecimal total = cart.getItems().stream()
                .map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        cart.setTotalPrice(total);
    }
}
