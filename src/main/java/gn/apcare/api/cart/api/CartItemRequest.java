package gn.apcare.api.cart.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record CartItemRequest(@NotBlank String productSlug, @Min(1) @Max(99) int quantity) {}
