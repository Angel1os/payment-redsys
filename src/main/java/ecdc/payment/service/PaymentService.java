package ecdc.payment.service;

import ecdc.payment.domain.request.CreatePaymentRequest;
import ecdc.payment.domain.request.RedsysNotificationRequest;
import ecdc.payment.record.Response;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.UUID;

public interface PaymentService {

    ResponseEntity<Response> initiatePayment(CreatePaymentRequest request);

    ResponseEntity<Response> findByOrderNumber(String orderNumber);

    ResponseEntity<Response> queryPaymentStatus(String orderNumber);

    ResponseEntity<Response> findAll(Map<String, String> queryParams);

    ResponseEntity<Response> processRedsysNotification(RedsysNotificationRequest request);

    ResponseEntity<Response> simulateConfirmation(String orderNumber);
}
