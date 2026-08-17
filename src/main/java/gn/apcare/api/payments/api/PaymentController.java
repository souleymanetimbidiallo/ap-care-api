package gn.apcare.api.payments.api;

import gn.apcare.api.payments.application.PaymentService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }

    @PostMapping("/orders/{reference}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    PaymentResponse create(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return service.create(UUID.fromString(jwt.getSubject()), reference);
    }

    @PostMapping("/public/payments/djomy/webhook")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void webhook(@RequestHeader(value = "X-Webhook-Signature", required = false) String signature, @RequestBody String body) {
        service.webhook(signature, body);
    }
}
