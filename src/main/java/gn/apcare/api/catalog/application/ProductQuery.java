package gn.apcare.api.catalog.application;

public record ProductQuery(String search, String category, Boolean available, Long minPrice, Long maxPrice, boolean featured) {}
