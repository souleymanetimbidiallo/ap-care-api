package gn.apcare.api.payments.infrastructure;

import gn.apcare.api.payments.application.PaymentException;
import gn.apcare.api.payments.application.PaymentGateway;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "djomy")
public class DjomyPaymentGateway implements PaymentGateway {
    private final RestClient client;
    private final String clientId;
    private final String clientSecret;

    public DjomyPaymentGateway(RestClient.Builder builder,
            @Value("${app.payments.djomy.base-url:https://sandbox-api.djomy.africa}") String baseUrl,
            @Value("${app.payments.djomy.client-id}") String clientId,
            @Value("${app.payments.djomy.client-secret}") String clientSecret) {
        this.client = builder.baseUrl(baseUrl).build();
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    @Override
    public GatewayPayment create(long amountGnf, String payerNumber, String orderReference, String returnUrl, String cancelUrl) {
        try {
            String apiKey = clientId + ":" + hmac(clientId, clientSecret);
            ApiEnvelope<Token> auth = client.post().uri("/v1/auth").header("X-API-KEY", apiKey)
                    .contentType(MediaType.APPLICATION_JSON).body(Map.of()).retrieve().body(tokenType());
            if (auth == null || !auth.success() || auth.data() == null || auth.data().accessToken() == null)
                throw new PaymentException("DJOMY_AUTH_FAILED", "Djomy n’a pas accepté les identifiants marchands.");
            var request = new PaymentRequest(amountGnf, "GN", normalizePhone(payerNumber), List.of("OM", "MOMO", "CARD"),
                    "Commande AP Care " + orderReference, orderReference, returnUrl, cancelUrl, Map.of("order_reference", orderReference));
            ApiEnvelope<CreatedPayment> response = client.post().uri("/v1/payments/gateway")
                    .header("X-API-KEY", apiKey).headers(headers -> headers.setBearerAuth(auth.data().accessToken()))
                    .contentType(MediaType.APPLICATION_JSON).body(request).retrieve().body(paymentType());
            if (response == null || !response.success() || response.data() == null)
                throw new PaymentException("DJOMY_PAYMENT_FAILED", response == null ? "Djomy est indisponible." : response.message());
            var data = response.data();
            return new GatewayPayment(data.transactionId(), data.status(), data.redirectUrl() != null ? data.redirectUrl() : data.paymentUrl());
        } catch (PaymentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new PaymentException("DJOMY_UNAVAILABLE", "Impossible de contacter Djomy pour le moment.", exception);
        }
    }

    public static String hmac(String value, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) { throw new IllegalStateException("Impossible de signer la requête Djomy", exception); }
    }

    private String normalizePhone(String phone) {
        String digits = phone.replaceAll("\\D", "");
        if (digits.startsWith("00")) return digits;
        if (digits.startsWith("224")) return "00" + digits;
        return digits.length() == 9 ? "00224" + digits : digits;
    }

    private org.springframework.core.ParameterizedTypeReference<ApiEnvelope<Token>> tokenType() {
        return new org.springframework.core.ParameterizedTypeReference<>() {};
    }
    private org.springframework.core.ParameterizedTypeReference<ApiEnvelope<CreatedPayment>> paymentType() {
        return new org.springframework.core.ParameterizedTypeReference<>() {};
    }
    record ApiEnvelope<T>(boolean success, String message, T data) {}
    record Token(String accessToken, String tokenType, long expiresIn) {}
    record CreatedPayment(UUID transactionId, String status, String redirectUrl, String paymentUrl) {}
}
