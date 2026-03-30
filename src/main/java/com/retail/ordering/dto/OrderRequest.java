package com.retail.ordering.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;

import java.util.List;

/**
 * DTO for placing a new order.
 *
 * <p>The client supplies the list of items they want to order plus a
 * shipping address.  Stock verification and price computation happen on
 * the server side in {@link com.retail.ordering.service.OrderService}.</p>
 */
@Data
public class OrderRequest {

    @NotEmpty(message = "Order must contain at least one item")
    @Valid
    private List<OrderItemRequest> items;

    @NotNull(message = "Shipping address is required")
    @Valid
    private ShippingAddressRequest shippingAddress;

    @NotBlank(message = "Payment method is required")
    private String paymentMethod; // e.g., CREDIT_CARD, UPI, COD

    /** A single line item within the order request. */
    @Data
    public static class OrderItemRequest {

        @NotBlank(message = "Product ID is required")
        private String productId;

        @Min(value = 1, message = "Quantity must be at least 1")
        private int quantity;
    }

    /** Delivery address provided by the customer. */
    @Data
    public static class ShippingAddressRequest {

        @NotBlank(message = "Full name is required")
        private String fullName;

        @NotBlank(message = "Address line 1 is required")
        private String addressLine1;

        private String addressLine2;

        @NotBlank(message = "City is required")
        private String city;

        @NotBlank(message = "State is required")
        private String state;

        @NotBlank(message = "Postal code is required")
        private String postalCode;

        @NotBlank(message = "Country is required")
        private String country;

        @Pattern(regexp = "^[+]?[0-9]{10,15}$", message = "Invalid phone number")
        private String phone;
    }
}
