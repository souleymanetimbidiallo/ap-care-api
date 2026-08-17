package gn.apcare.api.cart.application;

import gn.apcare.api.cart.api.CartItemRequest;
import gn.apcare.api.cart.api.CartItemResponse;
import gn.apcare.api.cart.api.CartResponse;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private final JdbcTemplate jdbc;
    public CartService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional(readOnly = true)
    public CartResponse get(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return CartResponse.empty();
        UUID token = parseToken(rawToken);
        var exists = jdbc.queryForObject("SELECT count(*) FROM carts WHERE token = ?", Integer.class, token);
        if (exists == null || exists == 0) return CartResponse.empty();
        List<CartItemResponse> items = jdbc.query("""
                SELECT p.slug, p.name, p.brand, (SELECT pi.url FROM product_images pi WHERE pi.product_id=p.id ORDER BY pi.is_primary DESC, pi.sort_order LIMIT 1) image_url,
                       p.price_gnf, ci.quantity, p.stock_quantity, p.status, p.deleted_at
                FROM cart_items ci JOIN carts c ON c.id=ci.cart_id JOIN products p ON p.id=ci.product_id
                WHERE c.token=? ORDER BY ci.created_at
                """, this::mapItem, token);
        return response(token, items);
    }

    @Transactional
    public CartResponse add(String rawToken, CartItemRequest request) {
        UUID token = ensureCart(rawToken);
        var product = product(request.productSlug());
        int current = jdbc.query("SELECT ci.quantity FROM cart_items ci JOIN carts c ON c.id=ci.cart_id WHERE c.token=? AND ci.product_id=?",
                rs -> rs.next() ? rs.getInt(1) : 0, token, product.id());
        int target = current + request.quantity();
        validateQuantity(target, product.stock(), product.available());
        jdbc.update("""
                INSERT INTO cart_items (cart_id, product_id, quantity) SELECT id, ?, ? FROM carts WHERE token=?
                ON CONFLICT (cart_id, product_id) DO UPDATE SET quantity=EXCLUDED.quantity, updated_at=now()
                """, product.id(), target, token);
        jdbc.update("UPDATE carts SET updated_at=now() WHERE token=?", token);
        return get(token.toString());
    }

    @Transactional
    public CartResponse update(String rawToken, CartItemRequest request) {
        UUID token = parseToken(rawToken);
        var product = product(request.productSlug());
        validateQuantity(request.quantity(), product.stock(), product.available());
        int changed = jdbc.update("UPDATE cart_items SET quantity=?, updated_at=now() WHERE cart_id=(SELECT id FROM carts WHERE token=?) AND product_id=?",
                request.quantity(), token, product.id());
        if (changed == 0) throw new CartException("CART_ITEM_NOT_FOUND", "Ce produit n’est pas dans le panier.");
        return get(token.toString());
    }

    @Transactional
    public CartResponse remove(String rawToken, String productSlug) {
        UUID token = parseToken(rawToken);
        var product = product(productSlug);
        jdbc.update("DELETE FROM cart_items WHERE cart_id=(SELECT id FROM carts WHERE token=?) AND product_id=?", token, product.id());
        return get(token.toString());
    }

    private UUID ensureCart(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            UUID token = parseToken(rawToken);
            Integer count = jdbc.queryForObject("SELECT count(*) FROM carts WHERE token=?", Integer.class, token);
            if (count != null && count > 0) return token;
        }
        return jdbc.queryForObject("INSERT INTO carts DEFAULT VALUES RETURNING token", UUID.class);
    }

    private ProductRow product(String slug) {
        return jdbc.query("SELECT id, stock_quantity, status='ACTIVE' AND deleted_at IS NULL FROM products WHERE slug=?",
                rs -> { if (!rs.next()) throw new CartException("PRODUCT_NOT_FOUND", "Produit introuvable."); return new ProductRow(rs.getObject(1, UUID.class), rs.getInt(2), rs.getBoolean(3)); }, slug);
    }

    private void validateQuantity(int quantity, int stock, boolean available) {
        if (!available || stock == 0) throw new CartException("PRODUCT_UNAVAILABLE", "Ce produit n’est plus disponible.");
        if (quantity > stock) throw new CartException("INSUFFICIENT_STOCK", "La quantité demandée dépasse le stock disponible.");
    }

    private UUID parseToken(String token) {
        try { return UUID.fromString(token); } catch (Exception exception) { throw new CartException("INVALID_CART", "Ce panier n’est pas valide."); }
    }

    private CartItemResponse mapItem(ResultSet rs, int row) throws SQLException {
        boolean available = "ACTIVE".equals(rs.getString("status")) && rs.getObject("deleted_at") == null && rs.getInt("stock_quantity") > 0;
        long price = rs.getLong("price_gnf"); int quantity = rs.getInt("quantity");
        return new CartItemResponse(rs.getString("slug"), rs.getString("name"), rs.getString("brand"), rs.getString("image_url"), price,
                quantity, rs.getInt("stock_quantity"), available, price * quantity);
    }

    private CartResponse response(UUID token, List<CartItemResponse> items) {
        return new CartResponse(token.toString(), items, items.stream().mapToInt(CartItemResponse::quantity).sum(), items.stream().mapToLong(CartItemResponse::lineTotalGnf).sum());
    }
    private record ProductRow(UUID id, int stock, boolean available) {}
}
