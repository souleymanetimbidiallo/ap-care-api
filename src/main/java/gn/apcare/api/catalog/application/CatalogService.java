package gn.apcare.api.catalog.application;

import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import gn.apcare.api.catalog.api.*;
import gn.apcare.api.catalog.domain.ProductStatus;
import gn.apcare.api.catalog.infrastructure.*;
import gn.apcare.api.shared.web.PageResponse;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private static final Set<String> ALLOWED_SORTS = Set.of("name", "priceGnf", "createdAt");
    private final CategoryRepository categories;
    private final ProductRepository products;
    public CatalogService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories; this.products = products;
    }
    public List<CategoryResponse> categories() {
        return categories.findAllByActiveTrueOrderByNameAsc().stream().map(CategoryResponse::from).toList();
    }
    public CategoryResponse category(String slug) {
        return categories.findBySlugAndActiveTrue(slug).map(CategoryResponse::from)
                .orElseThrow(() -> new CatalogNotFoundException("Catégorie introuvable."));
    }
    public PageResponse<ProductSummaryResponse> products(ProductQuery query, int page, int size,
            String sortBy, Sort.Direction direction) {
        var safeSort = ALLOWED_SORTS.contains(sortBy) ? sortBy : "createdAt";
        var pageable = PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 48), Sort.by(direction, safeSort));
        return PageResponse.from(products.findAll(ProductSpecifications.publicProducts(query), pageable)
                .map(ProductSummaryResponse::from));
    }
    public ProductDetailResponse product(String slug) {
        return products.findBySlugAndStatusAndDeletedAtIsNull(slug, ProductStatus.ACTIVE).map(ProductDetailResponse::from)
                .orElseThrow(() -> new CatalogNotFoundException("Produit introuvable."));
    }
}
