package gn.apcare.api.catalog.application;

import org.springframework.data.jpa.domain.Specification;
import gn.apcare.api.catalog.domain.Product;
import gn.apcare.api.catalog.domain.ProductStatus;

final class ProductSpecifications {
    private ProductSpecifications() {}
    static Specification<Product> publicProducts(ProductQuery query) {
        Specification<Product> specification = (root, cq, b) -> b.and(
                b.equal(root.get("status"), ProductStatus.ACTIVE), b.isNull(root.get("deletedAt")));
        if (query.search() != null && !query.search().isBlank()) {
            var pattern = "%" + query.search().strip().toLowerCase() + "%";
            specification = specification.and((root, cq, b) -> b.or(
                    b.like(b.lower(root.get("name")), pattern), b.like(b.lower(root.get("brand")), pattern),
                    b.like(b.lower(root.get("description")), pattern)));
        }
        if (query.category() != null && !query.category().isBlank())
            specification = specification.and((root, cq, b) -> b.equal(root.join("category").get("slug"), query.category()));
        if (Boolean.TRUE.equals(query.available()))
            specification = specification.and((root, cq, b) -> b.greaterThan(root.get("stockQuantity"), 0));
        else if (Boolean.FALSE.equals(query.available()))
            specification = specification.and((root, cq, b) -> b.equal(root.get("stockQuantity"), 0));
        if (query.minPrice() != null)
            specification = specification.and((root, cq, b) -> b.greaterThanOrEqualTo(root.get("priceGnf"), query.minPrice()));
        if (query.maxPrice() != null)
            specification = specification.and((root, cq, b) -> b.lessThanOrEqualTo(root.get("priceGnf"), query.maxPrice()));
        if (query.featured()) specification = specification.and((root, cq, b) -> b.isTrue(root.get("featured")));
        return specification;
    }
}
