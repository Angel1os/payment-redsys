package ecdc.payment.domain.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
@Schema(description = "Request sent by the EDC connector to initiate a Redsys payment for a priced asset.")
public class CreatePaymentRequest {

    @NotBlank(message = "assetId is required")
    @Schema(
            description = "Identifier of the EDC asset the consumer wants to pay for.",
            example = "dataset-redsys-sandbox-001",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String assetId;

    @Schema(
            description = "EDC contract negotiation id associated with this payment. This lets the connector resume the correct negotiation after payment confirmation.",
            example = "neg-sandbox-001"
    )
    private String contractNegotiationId;

    @Schema(description = "Consumer participant identifier, DID, BPN, or tenant id.", example = "consumer-test")
    private String consumerId;

    @Schema(description = "Provider participant identifier, DID, BPN, or tenant id.", example = "provider-test")
    private String providerId;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than zero")
    @Schema(
            description = "Payment amount in major currency units. The service converts it to Redsys minor units before signing, e.g. 2.49 EUR becomes 249.",
            example = "2.49",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String amount;

    @Size(min = 3, max = 3, message = "currency must be a 3-letter ISO code")
    @Schema(
            description = "Currency code. Use EUR, USD, GBP, or Redsys numeric currency such as 978. Defaults to configured Redsys currency when omitted.",
            example = "EUR"
    )
    private String currency;

    @Schema(description = "Human-readable asset/payment description sent in the Redsys merchant parameters.", example = "Redsys sandbox EDC asset payment")
    private String description;

    @NotBlank(message = "connectorCallbackUrl is required")
    @Schema(
            description = "Connector endpoint called by this service after Redsys confirms or rejects payment. The connector should continue/reject the EDC flow from this callback.",
            example = "https://connector.example.com/api/v1/payments/callback",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String connectorCallbackUrl;

    @Schema(
            description = "Optional override for Redsys server-to-server notification URL. Usually omitted so the configured public payment-service webhook is used.",
            example = "https://payment.example.com/api/v1/payments/notifications/redsys"
    )
    private String notificationUrl;

    @Schema(
            description = "Browser redirect URL used by Redsys when the user completes payment successfully. This is for user experience only, not connector authorization.",
            example = "https://connector.example.com/payment/success"
    )
    private String returnUrlOk;

    @Schema(
            description = "Browser redirect URL used by Redsys when payment fails or is cancelled. This is for user experience only.",
            example = "https://connector.example.com/payment/failed"
    )
    private String returnUrlKo;
}
