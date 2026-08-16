package gn.apcare.api.catalog.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "products")
public class Product {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false) private Category category;
    @Column(nullable = false, length = 200) private String name;
    @Column(nullable = false, unique = true, length = 220) private String slug;
    @Column(length = 160) private String brand;
    @Column(nullable = false, columnDefinition = "text") private String description;
    @Column(name = "price_gnf", nullable = false) private long priceGnf;
    @Column(name = "stock_quantity", nullable = false) private int stockQuantity;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ProductStatus status;
    @Column(name = "is_featured", nullable = false) private boolean featured;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Column(name = "deleted_at") private Instant deletedAt;
    @OneToMany(mappedBy = "product", fetch = FetchType.LAZY)
    @OrderBy("sortOrder ASC") private List<ProductImage> images = new ArrayList<>();
    protected Product() {}
    public UUID getId() { return id; }
    public Category getCategory() { return category; }
    public String getName() { return name; }
    public String getSlug() { return slug; }
    public String getBrand() { return brand; }
    public String getDescription() { return description; }
    public long getPriceGnf() { return priceGnf; }
    public int getStockQuantity() { return stockQuantity; }
    public boolean isFeatured() { return featured; }
    public Instant getCreatedAt() { return createdAt; }
    public List<ProductImage> getImages() { return List.copyOf(images); }
    public boolean isAvailable() { return status == ProductStatus.ACTIVE && stockQuantity > 0 && deletedAt == null; }
}
