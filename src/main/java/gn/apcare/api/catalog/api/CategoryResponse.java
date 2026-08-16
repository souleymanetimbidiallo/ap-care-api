package gn.apcare.api.catalog.api;

import java.util.UUID;
import gn.apcare.api.catalog.domain.Category;

public record CategoryResponse(UUID id, String name, String slug, String description) {
    public static CategoryResponse from(Category value) {
        return new CategoryResponse(value.getId(), value.getName(), value.getSlug(), value.getDescription());
    }
}
