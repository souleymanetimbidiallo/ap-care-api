package gn.apcare.api.cart.api;

import gn.apcare.api.cart.application.CartService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/cart")
public class PublicCartController {
    private final CartService service;
    public PublicCartController(CartService service) { this.service = service; }

    @GetMapping
    CartResponse get(@RequestHeader(value = "X-Cart-Token", required = false) String token) { return service.get(token); }

    @PostMapping("/items")
    CartResponse add(@RequestHeader(value = "X-Cart-Token", required = false) String token, @Valid @RequestBody CartItemRequest request) { return service.add(token, request); }

    @PatchMapping("/items")
    CartResponse update(@RequestHeader("X-Cart-Token") String token, @Valid @RequestBody CartItemRequest request) { return service.update(token, request); }

    @DeleteMapping("/items")
    CartResponse remove(@RequestHeader("X-Cart-Token") String token, @RequestParam String productSlug) { return service.remove(token, productSlug); }
}
