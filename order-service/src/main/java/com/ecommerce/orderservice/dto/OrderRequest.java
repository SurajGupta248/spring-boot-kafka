package com.ecommerce.orderservice.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * OrderRequest DTO for accepting order creation requests from API clients.
 * Includes validation annotations for input validation.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class OrderRequest {

    @NotNull(message = "Customer ID cannot be null")
    @Positive(message = "Customer ID must be positive")
    @JsonProperty("customer_id")
    private Long customerId;

    @NotBlank(message = "Customer email cannot be blank")
    @Email(message = "Customer email must be valid")
    @JsonProperty("customer_email")
    private String customerEmail;

    @NotBlank(message = "Customer phone cannot be blank")
    @Pattern(regexp = "^[0-9\\-\\+\\s()]*$", message = "Customer phone format is invalid")
    @JsonProperty("customer_phone")
    private String customerPhone;

    @NotNull(message = "Product ID cannot be null")
    @Positive(message = "Product ID must be positive")
    @JsonProperty("product_id")
    private Long productId;

    @NotBlank(message = "Product name cannot be blank")
    @JsonProperty("product_name")
    private String productName;

    @NotNull(message = "Quantity cannot be null")
    @Positive(message = "Quantity must be positive")
    private Integer quantity;

    @NotNull(message = "Unit price cannot be null")
    @DecimalMin(value = "0.01", message = "Unit price must be at least 0.01")
    @JsonProperty("unit_price")
    private BigDecimal unitPrice;

    @NotBlank(message = "Shipping address cannot be blank")
    @JsonProperty("shipping_address")
    private String shippingAddress;

    private String notes;

}

