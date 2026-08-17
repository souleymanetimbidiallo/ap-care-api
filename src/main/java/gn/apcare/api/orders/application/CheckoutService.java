package gn.apcare.api.orders.application;

import gn.apcare.api.orders.api.CheckoutRequest;
import gn.apcare.api.orders.api.OrderResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CheckoutService {
    private final JdbcTemplate jdbc;
    private final long homeDeliveryFee;
    public CheckoutService(JdbcTemplate jdbc, @Value("${app.checkout.conakry-delivery-fee-gnf:20000}") long homeDeliveryFee) { this.jdbc = jdbc; this.homeDeliveryFee = homeDeliveryFee; }

    @Transactional
    public OrderResponse checkout(UUID userId, String cartToken, CheckoutRequest request) {
        var existing = findByIdempotency(request.idempotencyKey(), userId);
        if (existing != null) return existing;
        UUID token = parse(cartToken);
        List<CartRow> items = jdbc.query("""
                SELECT p.id, p.slug, p.name, p.price_gnf, p.stock_quantity, p.status, p.deleted_at, ci.quantity
                FROM carts c JOIN cart_items ci ON ci.cart_id=c.id JOIN products p ON p.id=ci.product_id WHERE c.token=? FOR UPDATE OF p
                """, (rs, row) -> new CartRow(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getInt(5),
                        "ACTIVE".equals(rs.getString(6)) && rs.getObject(7) == null, rs.getInt(8)), token);
        if (items.isEmpty()) throw new CheckoutException("EMPTY_CART", "Votre panier est vide.");
        for (var item : items) if (!item.active() || item.quantity() > item.stock()) throw new CheckoutException("STOCK_CHANGED", "Le stock de « " + item.name() + " » a changé. Vérifiez votre panier.");
        if (request.deliveryMode() == CheckoutRequest.DeliveryMode.HOME_DELIVERY && blank(request.addressLine())) throw new CheckoutException("ADDRESS_REQUIRED", "Une adresse de livraison est requise.");
        long subtotal = items.stream().mapToLong(i -> i.price() * i.quantity()).sum();
        long fee = request.deliveryMode() == CheckoutRequest.DeliveryMode.HOME_DELIVERY ? homeDeliveryFee : 0;
        UUID orderId = UUID.randomUUID(); String reference = "AP-" + Instant.now().toEpochMilli() + "-" + ThreadLocalRandom.current().nextInt(100, 1000);
        jdbc.update("""
                INSERT INTO orders (id,user_id,reference,idempotency_key,delivery_mode,recipient_name,recipient_phone,city,district,address_line,delivery_notes,subtotal_gnf,delivery_fee_gnf,total_gnf)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)
                """, orderId, userId, reference, request.idempotencyKey(), request.deliveryMode().name(), request.recipientName().trim(), request.recipientPhone().replace(" ", ""),
                clean(request.city()), clean(request.district()), clean(request.addressLine()), clean(request.deliveryNotes()), subtotal, fee, subtotal + fee);
        for (var item : items) jdbc.update("INSERT INTO order_items (order_id,product_id,product_name,unit_price_gnf,quantity,line_total_gnf) VALUES (?,?,?,?,?,?)",
                orderId, item.id(), item.name(), item.price(), item.quantity(), item.price() * item.quantity());
        jdbc.update("DELETE FROM cart_items WHERE cart_id=(SELECT id FROM carts WHERE token=?)", token);
        return findByIdempotency(request.idempotencyKey(), userId);
    }

    @Transactional(readOnly = true)
    public OrderResponse get(UUID userId, String reference) {
        var key = jdbc.query("SELECT idempotency_key FROM orders WHERE user_id=? AND reference=?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null, userId, reference);
        if (key == null) throw new CheckoutException("ORDER_NOT_FOUND", "Commande introuvable.");
        return findByIdempotency(key, userId);
    }

    private OrderResponse findByIdempotency(UUID key, UUID userId) {
        var orders = jdbc.query("SELECT reference,status,delivery_mode,subtotal_gnf,delivery_fee_gnf,total_gnf,created_at FROM orders WHERE idempotency_key=? AND user_id=?",
                (rs, row) -> new OrderResponse(rs.getString(1), rs.getString(2), rs.getString(3), rs.getLong(4), rs.getLong(5), rs.getLong(6), rs.getTimestamp(7).toInstant(), List.of()), key, userId);
        if (orders.isEmpty()) return null;
        var order = orders.getFirst();
        var items = jdbc.query("SELECT p.slug,oi.product_name,oi.unit_price_gnf,oi.quantity,oi.line_total_gnf FROM order_items oi JOIN orders o ON o.id=oi.order_id JOIN products p ON p.id=oi.product_id WHERE o.idempotency_key=?",
                (rs, row) -> new OrderResponse.Item(rs.getString(1), rs.getString(2), rs.getLong(3), rs.getInt(4), rs.getLong(5)), key);
        return new OrderResponse(order.reference(), order.status(), order.deliveryMode(), order.subtotalGnf(), order.deliveryFeeGnf(), order.totalGnf(), order.createdAt(), items);
    }
    private UUID parse(String value) { try { return UUID.fromString(value); } catch (Exception e) { throw new CheckoutException("INVALID_CART", "Votre panier n’est pas valide."); } }
    private boolean blank(String value) { return value == null || value.isBlank(); }
    private String clean(String value) { return blank(value) ? null : value.trim(); }
    private record CartRow(UUID id, String slug, String name, long price, int stock, boolean active, int quantity) {}
}
