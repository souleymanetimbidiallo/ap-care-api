package gn.apcare.api.catalog.api;

import java.util.Comparator;
import java.util.UUID;
import gn.apcare.api.catalog.domain.Product;
import gn.apcare.api.catalog.domain.ProductImage;

public record ProductSummaryResponse(UUID id, String name, String slug, String brand, long priceGnf,
        boolean available, boolean featured, CategoryResponse category, ProductImageResponse primaryImage) {
    public static ProductSummaryResponse from(Product value) {
        var image = value.getImages().stream()
                .min(Comparator.comparing((ProductImage item) -> !item.isPrimary()).thenComparingInt(ProductImage::getSortOrder))
                .map(ProductImageResponse::from).orElse(null);
        return new ProductSummaryResponse(value.getId(), value.getName(), value.getSlug(), value.getBrand(),
                value.getPriceGnf(), value.isAvailable(), value.isFeatured(), CategoryResponse.from(value.getCategory()), image);
    }
}
