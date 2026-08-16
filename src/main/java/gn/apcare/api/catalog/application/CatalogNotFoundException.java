package gn.apcare.api.catalog.application;

public class CatalogNotFoundException extends RuntimeException {
    public CatalogNotFoundException(String message) { super(message); }
}
