package gn.apcare.api.cart.api;

public record CartItemResponse(String productSlug, String name, String brand, String imageUrl, long unitPriceGnf,
        int quantity, int stockQuantity, boolean available, long lineTotalGnf) {}
