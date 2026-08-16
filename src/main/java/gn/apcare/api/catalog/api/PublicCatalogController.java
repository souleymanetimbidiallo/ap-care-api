package gn.apcare.api.catalog.api;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import gn.apcare.api.catalog.application.*;
import gn.apcare.api.shared.web.PageResponse;

@RestController
@RequestMapping("/api/v1/public")
public class PublicCatalogController {
    private final CatalogService catalog;
    public PublicCatalogController(CatalogService catalog) { this.catalog = catalog; }
    @GetMapping("/categories") List<CategoryResponse> categories() { return catalog.categories(); }
    @GetMapping("/categories/{slug}") CategoryResponse category(@PathVariable String slug) { return catalog.category(slug); }
    @GetMapping("/products")
    PageResponse<ProductSummaryResponse> products(@RequestParam(required = false) String q,
            @RequestParam(required = false) String category, @RequestParam(required = false) Boolean available,
            @RequestParam(required = false) Long minPrice, @RequestParam(required = false) Long maxPrice,
            @RequestParam(defaultValue = "false") boolean featured, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size, @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        return catalog.products(new ProductQuery(q, category, available, minPrice, maxPrice, featured), page, size, sort, direction);
    }
    @GetMapping("/products/{slug}") ProductDetailResponse product(@PathVariable String slug) { return catalog.product(slug); }
}
