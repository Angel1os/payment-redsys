package ecdc.payment.domain.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreatePaymentRequest {

    @NotBlank(message = "assetId is required")
    private String assetId;

    private String contractNegotiationId;

    private String consumerId;

    private String providerId;

    @NotNull(message = "amount is required")
    @DecimalMin(value = "0.01", message = "amount must be greater than zero")
    private String amount;

    @Size(min = 3, max = 3, message = "currency must be a 3-letter ISO code")
    private String currency;

    private String description;

    @NotBlank(message = "connectorCallbackUrl is required")
    private String connectorCallbackUrl;

    private String notificationUrl;

    private String returnUrlOk;

    private String returnUrlKo;
}
