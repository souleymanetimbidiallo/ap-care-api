package gn.apcare.api.orders.api;

import java.time.Instant;
import java.util.List;

public record OrderResponse(String reference, String status, String deliveryMode, long subtotalGnf, long deliveryFeeGnf,
        long totalGnf, Instant createdAt, List<Item> items) {
    public record Item(String productSlug, String productName, long unitPriceGnf, int quantity, long lineTotalGnf) {}
}
