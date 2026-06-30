package ecdc.payment.domain.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Redsys payment notification payload. Redsys sends these fields as form-url-encoded values; JSON is also accepted for testing.")
public class RedsysNotificationRequest {

    @NotBlank(message = "Ds_SignatureVersion is required")
    @Schema(
            description = "Redsys signature version. For the current sandbox redirect integration this must be HMAC_SHA512_V2.",
            example = "HMAC_SHA512_V2",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String dsSignatureVersion;

    @NotBlank(message = "Ds_MerchantParameters is required")
    @Schema(
            description = "Base64URL-encoded Redsys JSON payload containing Ds_Order, Ds_Response, Ds_Amount and related transaction details.",
            example = "eyJEc19PcmRlciI6IjEyMzQ1Njc4OTAxIiwiRHNfUmVzcG9uc2UiOiIwMDAwIn0",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String dsMerchantParameters;

    @NotBlank(message = "Ds_Signature is required")
    @Schema(
            description = "Redsys signature for Ds_MerchantParameters. The service validates this before marking payment as paid or failed.",
            example = "DfXW23aJNwzzLH2IoV5c9YiRKOf4cUgTbd4XtDIxDM_P-XEr79S3cQy_GZUl6P2Sf-udXwRGI0_NoLJ3ChIJkg",
            requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String dsSignature;
}
