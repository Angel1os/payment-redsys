package ecdc.payment.controller;

import ecdc.payment.domain.request.CreatePaymentRequest;
import ecdc.payment.domain.request.RedsysNotificationRequest;
import ecdc.payment.record.Response;
import ecdc.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static ecdc.payment.utility.AppConstants.PAYMENT_CONTEXT_PATH;

@RestController
@RequestMapping(PAYMENT_CONTEXT_PATH)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Endpoints", description = "Endpoints used by the EDC connector to initiate and query Redsys payments")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    Response findPayments(@RequestParam Map<String, String> params) {
        return paymentService.findAll(params).getBody();
    }

    @PostMapping
    ResponseEntity<Response> initiatePayment(@Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.initiatePayment(request);
    }

    @GetMapping("/{orderNumber}")
    Response findPaymentByOrderNumber(@PathVariable String orderNumber) {
        return paymentService.findByOrderNumber(orderNumber).getBody();
    }

    @GetMapping("/{orderNumber}/status")
    Response queryPaymentStatus(@PathVariable String orderNumber) {
        return paymentService.queryPaymentStatus(orderNumber).getBody();
    }

    @PostMapping("/{orderNumber}/simulate-confirmation")
    Response simulateConfirmation(@PathVariable String orderNumber) {
        return paymentService.simulateConfirmation(orderNumber).getBody();
    }
}
