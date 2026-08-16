package gn.apcare.api.catalog.infrastructure;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import gn.apcare.api.catalog.domain.Product;
import gn.apcare.api.catalog.domain.ProductStatus;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @EntityGraph(attributePaths = {"category", "images"})
    Optional<Product> findBySlugAndStatusAndDeletedAtIsNull(String slug, ProductStatus status);
}
