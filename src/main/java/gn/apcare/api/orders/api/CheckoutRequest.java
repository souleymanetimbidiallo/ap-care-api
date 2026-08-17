package gn.apcare.api.orders.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record CheckoutRequest(
        @NotNull UUID idempotencyKey,
        @NotNull DeliveryMode deliveryMode,
        @NotBlank @Size(max = 200) String recipientName,
        @NotBlank @Pattern(regexp = "^\\+?[0-9 ]{8,20}$") String recipientPhone,
        @Size(max = 120) String city,
        @Size(max = 160) String district,
        @Size(max = 500) String addressLine,
        @Size(max = 500) String deliveryNotes
) {
    public enum DeliveryMode { HOME_DELIVERY, PICKUP }
}
