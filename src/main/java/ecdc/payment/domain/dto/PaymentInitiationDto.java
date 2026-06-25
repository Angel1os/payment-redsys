package ecdc.payment.domain.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PaymentInitiationDto {
    private String orderNumber;
    private String paymentStatus;
    private String redirectUrl;
    private String dsMerchantParameters;
    private String dsSignature;
    private String dsSignatureVersion;
    private String connectorCallbackUrl;
    private boolean simulated;
    private boolean verified;
}
