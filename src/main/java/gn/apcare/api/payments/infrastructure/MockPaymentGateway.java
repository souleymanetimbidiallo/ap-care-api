package gn.apcare.api.payments.infrastructure;

import gn.apcare.api.payments.application.PaymentGateway;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.payments.provider", havingValue = "mock", matchIfMissing = true)
public class MockPaymentGateway implements PaymentGateway {
    @Override
    public GatewayPayment create(long amountGnf, String payerNumber, String orderReference, String returnUrl, String cancelUrl) {
        return new GatewayPayment(UUID.randomUUID(), "SUCCESS", returnUrl + "?payment=success&source=mock");
    }
}
