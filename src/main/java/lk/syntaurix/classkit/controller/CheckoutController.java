package lk.syntaurix.classkit.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lk.syntaurix.classkit.dto.CheckoutOrderDtos;
import lk.syntaurix.classkit.dto.response.StandardResponse;
import lk.syntaurix.classkit.security.AuthenticatedPrincipal;
import lk.syntaurix.classkit.service.CheckoutOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/checkout")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Checkout", description = "Checkout quote calculation and idempotent order submission")
public class CheckoutController {

    private final CheckoutOrderService orderService;

    @PostMapping("/quote")
    @Operation(summary = "Calculate checkout totals, shipping, and enabled payment options")
    public StandardResponse<CheckoutOrderDtos.CheckoutQuoteDto> createQuote(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestBody CheckoutOrderDtos.CheckoutQuoteRequest req) {
        return StandardResponse.ok("Checkout quote generated.", orderService.createCheckoutQuote(p.id(), req));
    }

    @PostMapping("/orders")
    @Operation(summary = "Submit order using a valid checkout quote and X-Request-ID")
    public ResponseEntity<StandardResponse<CheckoutOrderDtos.OrderDetailDto>> placeOrder(
            @AuthenticationPrincipal AuthenticatedPrincipal p,
            @RequestHeader(value = "X-Request-ID", required = false) String requestId,
            @Valid @RequestBody CheckoutOrderDtos.CheckoutOrderRequest req) {
        CheckoutOrderDtos.OrderDetailDto order = orderService.placeOrder(p.id(), requestId, req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(StandardResponse.created("Order placed successfully.", order));
    }
}
