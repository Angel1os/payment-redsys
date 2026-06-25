package ecdc.payment.controller;

import ecdc.payment.domain.request.RedsysNotificationRequest;
import ecdc.payment.record.Response;
import ecdc.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/payments/notifications")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Redsys Notifications", description = "Webhook endpoints called by Redsys after payment completion")
public class RedsysNotificationController {

    private final PaymentService paymentService;

    @PostMapping(value = "/redsys", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Response> receiveJsonNotification(@Valid @RequestBody RedsysNotificationRequest request) {
        return paymentService.processRedsysNotification(request);
    }

    @PostMapping(value = "/redsys", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    ResponseEntity<Response> receiveFormNotification(@RequestParam MultiValueMap<String, String> formData) {
        RedsysNotificationRequest request = new RedsysNotificationRequest();
        request.setDsSignatureVersion(first(formData, "Ds_SignatureVersion"));
        request.setDsMerchantParameters(first(formData, "Ds_MerchantParameters"));
        request.setDsSignature(first(formData, "Ds_Signature"));
        return paymentService.processRedsysNotification(request);
    }

    private String first(MultiValueMap<String, String> formData, String key) {
        return formData.getFirst(key);
    }
}
