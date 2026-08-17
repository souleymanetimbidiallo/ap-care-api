package gn.apcare.api.orders.api;

import gn.apcare.api.orders.application.CheckoutService;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class CheckoutController {
    private final CheckoutService service;
    public CheckoutController(CheckoutService service) { this.service = service; }
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderResponse checkout(@AuthenticationPrincipal Jwt jwt, @RequestHeader("X-Cart-Token") String cartToken, @Valid @RequestBody CheckoutRequest request) {
        return service.checkout(UUID.fromString(jwt.getSubject()), cartToken, request);
    }

    @GetMapping("/{reference}")
    OrderResponse get(@AuthenticationPrincipal Jwt jwt, @PathVariable String reference) {
        return service.get(UUID.fromString(jwt.getSubject()), reference);
    }
}
