package ecdc.payment.domain.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class RedsysNotificationRequest {

    @NotBlank(message = "Ds_SignatureVersion is required")
    private String dsSignatureVersion;

    @NotBlank(message = "Ds_MerchantParameters is required")
    private String dsMerchantParameters;

    @NotBlank(message = "Ds_Signature is required")
    private String dsSignature;
}
