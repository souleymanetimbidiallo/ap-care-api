package gn.apcare.api.catalog.api;

import java.util.UUID;
import gn.apcare.api.catalog.domain.ProductImage;

public record ProductImageResponse(UUID id, String url, String altText, boolean primary) {
    static ProductImageResponse from(ProductImage value) {
        return new ProductImageResponse(value.getId(), value.getUrl(), value.getAltText(), value.isPrimary());
    }
}
