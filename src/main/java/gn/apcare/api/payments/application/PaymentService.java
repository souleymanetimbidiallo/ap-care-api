package gn.apcare.api.payments.application;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import gn.apcare.api.payments.api.PaymentResponse;
import gn.apcare.api.payments.infrastructure.DjomyPaymentGateway;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final JdbcTemplate jdbc;
    private final PaymentGateway gateway;
    private final ObjectMapper mapper;
    private final String webBaseUrl;
    private final String provider;
    private final String webhookSecret;

    public PaymentService(JdbcTemplate jdbc, PaymentGateway gateway, ObjectMapper mapper,
            @Value("${app.web.base-url:http://localhost:3000}") String webBaseUrl,
            @Value("${app.payments.provider:mock}") String provider,
            @Value("${app.payments.djomy.client-secret:}") String webhookSecret) {
        this.jdbc = jdbc; this.gateway = gateway; this.mapper = mapper; this.webBaseUrl = webBaseUrl;
        this.provider = provider; this.webhookSecret = webhookSecret;
    }

    @Transactional
    public PaymentResponse create(UUID userId, String reference) {
        var order = jdbc.query("SELECT id,total_gnf,recipient_phone,status FROM orders WHERE user_id=? AND reference=? FOR UPDATE",
                (rs, row) -> new OrderRow(rs.getObject(1, UUID.class), rs.getLong(2), rs.getString(3), rs.getString(4)), userId, reference);
        if (order.isEmpty()) throw new PaymentException("ORDER_NOT_FOUND", "Commande introuvable.");
        var existing = latest(order.getFirst().id());
        if (existing != null && ("SUCCESS".equals(existing.status()) || "CREATED".equals(existing.status()) || "PENDING".equals(existing.status()))) return existing;
        String confirmation = webBaseUrl + "/commandes/" + reference + "/confirmation";
        var created = gateway.create(order.getFirst().total(), order.getFirst().phone(), reference, confirmation, confirmation + "?payment=cancelled");
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO payments(id,order_id,provider,provider_transaction_id,status,amount_gnf,redirect_url) VALUES (?,?,?,?,?,?,?)",
                id, order.getFirst().id(), provider.toUpperCase(), created.transactionId(), normalize(created.status()), order.getFirst().total(), created.redirectUrl());
        if ("SUCCESS".equals(normalize(created.status()))) jdbc.update("UPDATE orders SET status='CONFIRMED',updated_at=now() WHERE id=?", order.getFirst().id());
        return latest(order.getFirst().id());
    }

    @Transactional
    public void webhook(String signature, String body) {
        if (webhookSecret.isBlank() || signature == null || !signature.startsWith("v1:")) throw new PaymentException("INVALID_WEBHOOK_SIGNATURE", "Signature Djomy invalide.");
        String expected = DjomyPaymentGateway.hmac(body, webhookSecret);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), signature.substring(3).getBytes(StandardCharsets.UTF_8)))
            throw new PaymentException("INVALID_WEBHOOK_SIGNATURE", "Signature Djomy invalide.");
        try {
            JsonNode root = mapper.readTree(body); UUID eventId = UUID.fromString(root.path("eventId").asText());
            if (jdbc.queryForObject("SELECT count(*) FROM payment_webhook_events WHERE event_id=?", Integer.class, eventId) > 0) return;
            JsonNode data = root.path("data"); JsonNode payment = data.has("payment") ? data.path("payment") : data;
            UUID transactionId = UUID.fromString(payment.path("transactionId").asText()); String status = normalize(payment.path("status").asText());
            jdbc.update("INSERT INTO payment_webhook_events(event_id,event_type) VALUES (?,?)", eventId, root.path("eventType").asText());
            jdbc.update("UPDATE payments SET status=?,updated_at=now() WHERE provider_transaction_id=?", status, transactionId);
            if ("SUCCESS".equals(status)) jdbc.update("UPDATE orders SET status='CONFIRMED',updated_at=now() WHERE id=(SELECT order_id FROM payments WHERE provider_transaction_id=?)", transactionId);
        } catch (PaymentException exception) { throw exception; }
        catch (Exception exception) { throw new PaymentException("INVALID_WEBHOOK", "Webhook Djomy invalide.", exception); }
    }

    private PaymentResponse latest(UUID orderId) {
        return jdbc.query("SELECT id,provider_transaction_id,provider,status,amount_gnf,redirect_url FROM payments WHERE order_id=? ORDER BY created_at DESC LIMIT 1",
                rs -> rs.next() ? new PaymentResponse(rs.getObject(1, UUID.class), rs.getObject(2, UUID.class), rs.getString(3), rs.getString(4), rs.getLong(5), rs.getString(6)) : null, orderId);
    }
    private String normalize(String status) {
        return switch (status == null ? "FAILED" : status.toUpperCase()) {
            case "AUTHORIZED", "CAPTURED", "SUCCESS" -> "SUCCESS";
            case "CREATED", "PENDING", "REDIRECTED", "FAILED", "CANCELLED", "TIMEOUT", "REFUNDED" -> status.toUpperCase();
            default -> "FAILED";
        };
    }
    private record OrderRow(UUID id, long total, String phone, String status) {}
}
