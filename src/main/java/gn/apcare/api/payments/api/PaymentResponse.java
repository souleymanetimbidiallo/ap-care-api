package gn.apcare.api.payments.api;

import java.util.UUID;

public record PaymentResponse(UUID id, UUID transactionId, String provider, String status, long amountGnf,
        String redirectUrl) {}
