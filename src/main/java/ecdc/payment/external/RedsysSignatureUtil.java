package ecdc.payment.external;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
public final class RedsysSignatureUtil {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String SIGNATURE_VERSION = "HMAC_SHA256_V1";

    private RedsysSignatureUtil() {
    }

    public static String signatureVersion() {
        return SIGNATURE_VERSION;
    }

    public static String createMerchantParameters(String merchantJson) {
        return Base64.getEncoder().encodeToString(merchantJson.getBytes(StandardCharsets.UTF_8));
    }

    public static String createMerchantSignature(String orderNumber, String merchantParameters, String secretKey) {
        try {
            byte[] key = decodeSecretKey(secretKey);
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(key, HMAC_SHA256));
            byte[] signature = mac.doFinal((orderNumber + merchantParameters).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature);
        } catch (Exception e) {
            log.error("Failed to create Redsys merchant signature", e);
            throw new IllegalStateException("Unable to sign Redsys merchant parameters", e);
        }
    }

    public static String createNotificationSignature(String merchantParameters, String secretKey) {
        try {
            byte[] key = decodeSecretKey(secretKey);
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(key, HMAC_SHA256));
            byte[] signature = mac.doFinal(merchantParameters.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(signature);
        } catch (Exception e) {
            log.error("Failed to create Redsys notification signature", e);
            throw new IllegalStateException("Unable to sign Redsys notification", e);
        }
    }

    public static boolean isValidNotificationSignature(String merchantParameters,
                                                       String receivedSignature,
                                                       String secretKey) {
        String expected = createNotificationSignature(merchantParameters, secretKey);
        return expected.equals(receivedSignature);
    }

    public static String decodeMerchantParameters(String merchantParameters) {
        byte[] decoded = Base64.getDecoder().decode(merchantParameters);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    private static byte[] decodeSecretKey(String secretKey) {
        try {
            return Base64.getDecoder().decode(secretKey);
        } catch (IllegalArgumentException ex) {
            return secretKey.getBytes(StandardCharsets.UTF_8);
        }
    }
}
