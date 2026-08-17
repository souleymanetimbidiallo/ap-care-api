package gn.apcare.api.payments.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface PaymentGateway {
    GatewayPayment create(long amountGnf, String payerNumber, String orderReference, String returnUrl, String cancelUrl);
    record GatewayPayment(UUID transactionId, String status, String redirectUrl) {}
    record PaymentRequest(long amount, String countryCode, String payerNumber, List<String> allowedPaymentMethods,
            String description, String merchantPaymentReference, String returnUrl, String cancelUrl,
            Map<String, Object> metadata) {}
}
