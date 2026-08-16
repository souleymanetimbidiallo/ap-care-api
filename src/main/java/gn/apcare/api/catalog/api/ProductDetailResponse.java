package gn.apcare.api.catalog.api;

import java.util.List;
import java.util.UUID;
import gn.apcare.api.catalog.domain.Product;

public record ProductDetailResponse(UUID id, String name, String slug, String brand, String description,
        long priceGnf, int stockQuantity, boolean available, boolean featured, CategoryResponse category,
        List<ProductImageResponse> images) {
    public static ProductDetailResponse from(Product value) {
        return new ProductDetailResponse(value.getId(), value.getName(), value.getSlug(), value.getBrand(),
                value.getDescription(), value.getPriceGnf(), value.getStockQuantity(), value.isAvailable(), value.isFeatured(),
                CategoryResponse.from(value.getCategory()), value.getImages().stream().map(ProductImageResponse::from).toList());
    }
}
