package gn.apcare.api.cart.api;

import java.util.List;

public record CartResponse(String token, List<CartItemResponse> items, int itemCount, long subtotalGnf) {
    public static CartResponse empty() { return new CartResponse(null, List.of(), 0, 0); }
}
