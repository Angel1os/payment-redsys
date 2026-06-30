package ecdc.payment.controller;

import ecdc.payment.domain.request.CreatePaymentRequest;
import ecdc.payment.record.Response;
import ecdc.payment.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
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
import org.springframework.web.bind.annotation.*;

import java.util.Map;

import static ecdc.payment.utility.AppConstants.PAYMENT_CONTEXT_PATH;

@RestController
@RequestMapping(PAYMENT_CONTEXT_PATH)
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Payment Endpoints", description = "Endpoints used by the EDC connector to initiate and query Redsys payments")
public class PaymentController {

    private static final String INITIATE_PAYMENT_REQUEST = """
            {
              "assetId": "dataset-redsys-sandbox-001",
              "contractNegotiationId": "neg-sandbox-001",
              "consumerId": "consumer-test",
              "providerId": "provider-test",
              "amount": "2.49",
              "currency": "EUR",
              "description": "Redsys sandbox EDC asset payment",
              "connectorCallbackUrl": "https://connector.example.com/api/v1/payments/callback",
              "returnUrlOk": "https://connector.example.com/payment/success",
              "returnUrlKo": "https://connector.example.com/payment/failed"
            }
            """;

    private static final String INITIATE_PAYMENT_RESPONSE = """
            {
              "message": "Payment initiated successfully",
              "httpStatus": 201,
              "statusCode": 0,
              "data": {
                "orderNumber": "1234ABCDEF12",
                "paymentStatus": "PENDING",
                "redirectUrl": "https://sis-t.redsys.es:25443/sis/realizarPago",
                "dsMerchantParameters": "eyJEU19NRVJDSEFOVF9BTU9VTlQiOiIyNDkifQ",
                "dsSignature": "DfXW23aJNwzzLH2IoV5c9YiRKOf4cUgTbd4XtDIxDM_P-XEr79S3cQy_GZUl6P2Sf-udXwRGI0_NoLJ3ChIJkg",
                "dsSignatureVersion": "HMAC_SHA512_V2",
                "connectorCallbackUrl": "https://connector.example.com/api/v1/payments/callback",
                "simulated": false,
                "verified": false
              },
              "dateTime": "2026-06-30T08:00:00Z"
            }
            """;

    private static final String PAYMENT_STATUS_RESPONSE = """
            {
              "message": "Record successfully retrieved by id",
              "httpStatus": 200,
              "statusCode": 0,
              "data": {
                "payment": {
                  "orderNumber": "1234ABCDEF12",
                  "amount": 2.49,
                  "currency": "978",
                  "paymentStatus": "PAID",
                  "assetId": "dataset-redsys-sandbox-001",
                  "contractNegotiationId": "neg-sandbox-001",
                  "redsysResponseCode": "0000",
                  "redsysAuthorisationCode": "123456",
                  "connectorNotified": true,
                  "connectorNotificationError": null
                },
                "redsys": {
                  "Ds_Response": "0000",
                  "Ds_Order": "1234ABCDEF12"
                },
                "verified": true
              },
              "dateTime": "2026-06-30T08:02:00Z"
            }
            """;

    private static final String ERROR_RESPONSE = """
            {
              "message": "No payment record found!",
              "httpStatus": 404,
              "statusCode": 1,
              "data": null,
              "dateTime": "2026-06-30T08:00:00Z"
            }
            """;

    private final PaymentService paymentService;

    @Operation(
            summary = "List payment transactions",
            description = """
                    Returns payment records stored by the service. Use this for admin/debug views, not for the main connector flow.
                    Supported query parameters include page, size, sortBy and sortDir.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payments retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = ERROR_RESPONSE)))
    })
    @GetMapping
    Response findPayments(
            @Parameter(
                    description = "Optional list parameters. Examples: page=1, size=25, sortBy=createdAt, sortDir=desc",
                    in = ParameterIn.QUERY
            )
            @RequestParam Map<String, String> params) {
        return paymentService.findAll(params).getBody();
    }

    @Operation(
            summary = "Initiate Redsys payment for an EDC asset",
            description = """
                    Called by the EDC connector when a consumer wants to pay for a priced asset.
                    The service creates a local payment record, generates a Redsys order number, signs Redsys merchant parameters,
                    and returns the redirect form fields required to send the user to Redsys checkout.

                    After Redsys confirms payment through the notification URL, this service posts a payment confirmation event to connectorCallbackUrl.
                    """
    )
    @io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            description = "Payment initiation payload. assetId, amount and connectorCallbackUrl are required.",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = CreatePaymentRequest.class),
                    examples = @ExampleObject(name = "EDC asset payment", value = INITIATE_PAYMENT_REQUEST)
            )
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Payment initiated and Redsys checkout fields generated",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = INITIATE_PAYMENT_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "Invalid request payload",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "409", description = "Payment already completed for this contract negotiation",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected server error",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class)))
    })
    @PostMapping
    ResponseEntity<Response> initiatePayment(@Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.initiatePayment(request);
    }

    @Operation(
            summary = "Get a payment by Redsys order number",
            description = "Returns the local payment transaction identified by its Redsys order number."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "404", description = "Payment not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = ERROR_RESPONSE)))
    })
    @GetMapping("/{orderNumber}")
    Response findPaymentByOrderNumber(
            @Parameter(description = "Redsys order number generated by the payment service.", example = "1234ABCDEF12", required = true)
            @PathVariable String orderNumber) {
        return paymentService.findByOrderNumber(orderNumber).getBody();
    }

    @Operation(
            summary = "Query payment verification status",
            description = """
                    Returns local payment state plus provider status data. This endpoint is useful for support/debugging.
                    The primary connector integration is callback-based: the connector should wait for connectorCallbackUrl rather than polling this endpoint.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Payment status retrieved successfully",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = PAYMENT_STATUS_RESPONSE))),
            @ApiResponse(responseCode = "404", description = "Payment not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = ERROR_RESPONSE)))
    })
    @GetMapping("/{orderNumber}/status")
    Response queryPaymentStatus(
            @Parameter(description = "Redsys order number generated by the payment service.", example = "1234ABCDEF12", required = true)
            @PathVariable String orderNumber) {
        return paymentService.queryPaymentStatus(orderNumber).getBody();
    }

    @Operation(
            summary = "Manually confirm a simulated payment",
            description = """
                    Development-only endpoint. It builds a simulated successful Redsys notification and processes it as if Redsys had called the webhook.
                    This endpoint is only available when redsys.simulation-enabled=true.
                    """
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Simulated confirmation processed",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = PAYMENT_STATUS_RESPONSE))),
            @ApiResponse(responseCode = "400", description = "Simulation disabled",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class))),
            @ApiResponse(responseCode = "404", description = "Payment not found",
                    content = @Content(mediaType = MediaType.APPLICATION_JSON_VALUE, schema = @Schema(implementation = Response.class),
                            examples = @ExampleObject(value = ERROR_RESPONSE)))
    })
    @PostMapping("/{orderNumber}/simulate-confirmation")
    Response simulateConfirmation(
            @Parameter(description = "Redsys order number generated by the payment service.", example = "1234ABCDEF12", required = true)
            @PathVariable String orderNumber) {
        return paymentService.simulateConfirmation(orderNumber).getBody();
    }
}
