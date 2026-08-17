package gn.apcare.api.orders.application;

public class CheckoutException extends RuntimeException {
    private final String code;
    public CheckoutException(String code, String message) { super(message); this.code = code; }
    public String getCode() { return code; }
}
