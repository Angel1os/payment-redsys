package ecdc.payment.controller;

import ecdc.payment.domain.request.RedsysNotificationRequest;
import ecdc.payment.record.Response;
import ecdc.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

    private static final String REDSYS_NOTIFICATION_JSON = """
            {
              "dsSignatureVersion": "HMAC_SHA512_V2",
              "dsMerchantParameters": "eyJEc19PcmRlciI6IjEyMzQ1Njc4OTAxIiwiRHNfUmVzcG9uc2UiOiIwMDAwIn0",
              "dsSignature": "DfXW23aJNwzzLH2IoV5c9YiRKOf4cUgTbd4XtDIxDM_P-XEr79S3cQy_GZUl6P2Sf-udXwRGI0_NoLJ3ChIJkg"
            }
            """;

    private static final String REDSYS_NOTIFICATION_RESPONSE = """
            {
              "message": "Redsys notification processed successfully",
              "httpStatus": 200,
              "statusCode": 0,
              "data": {
                "orderNumber": "1234ABCDEF12",
                "paymentStatus": "PAID",
                "assetId": "dataset-redsys-sandbox-001",
                "contractNegotiationId": "neg-sandbox-001",
                "redsysResponseCode": "0000",
                "redsysAuthorisationCode": "123456",
                "connectorNotified": true,
                "connectorNotificationError": null
              },
              "dateTime": "2026-06-30T08:05:00Z"
            }
            """;

    private static final String INVALID_SIGNATURE_RESPONSE = """
            {
              "message": "Invalid Redsys notification signature",
              "httpStatus": 401,
              "statusCode": 1,
              "data": null,
              "dateTime": "2026-06-30T08:05:00Z"
            }
            """;

    private final PaymentService paymentService;

    @Operation(
            summary = "Receive Redsys notification as JSON",
            description = """
                    Testing-friendly webhook variant that accepts the Redsys notification fields as JSON.
                    Redsys itself normally calls the form-url-encoded endpoint, but this JSON endpoint is useful for Postman, Swagger and automated tests.

                    The service validates Ds_Signature before updating payment state. If Ds_Response is 0000 or 0900, the payment becomes PAID and the connector callback is triggered.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Redsys signed notification fields.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = RedsysNotificationRequest.class),
                    examples = @ExampleObject(name = "Redsys JSON notification", value = REDSYS_NOTIFICATION_JSON)
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification verified and processed",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = REDSYS_NOTIFICATION_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid notification fields",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "401", description = "Invalid or unsupported Redsys signature",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = INVALID_SIGNATURE_RESPONSE))),
            @ApiResponse(responseCode = "404", description = "No local payment found for Redsys Ds_Order",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "502", description = "Redsys payload could not be decoded",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class)))
    })
    @PostMapping(value = "/redsys", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Response> receiveJsonNotification(@Valid @RequestBody RedsysNotificationRequest request) {
        return paymentService.processRedsysNotification(request);
    }

    @Operation(
            summary = "Receive Redsys notification as form-url-encoded data",
            description = """
                    Production Redsys webhook endpoint. Redsys posts Ds_SignatureVersion, Ds_MerchantParameters and Ds_Signature as form fields.
                    Configure redsys.notification-url to point to this endpoint on the public payment-service URL.

                    Example form fields:
                    Ds_SignatureVersion=HMAC_SHA512_V2
                    Ds_MerchantParameters=<base64url payload>
                    Ds_Signature=<base64url signature>
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Notification verified and processed",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = REDSYS_NOTIFICATION_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "Missing or invalid notification fields",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "401", description = "Invalid or unsupported Redsys signature",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = INVALID_SIGNATURE_RESPONSE))),
            @ApiResponse(responseCode = "404", description = "No local payment found for Redsys Ds_Order",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "502", description = "Redsys payload could not be decoded",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class)))
    })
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
