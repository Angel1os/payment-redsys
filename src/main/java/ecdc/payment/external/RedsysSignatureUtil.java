package ecdc.payment.external;

import lombok.extern.slf4j.Slf4j;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Slf4j
public final class RedsysSignatureUtil {

    private static final String AES_CBC = "AES/CBC/PKCS5Padding";
    private static final String AES = "AES";
    private static final String HMAC_SHA512 = "HmacSHA512";
    private static final String SIGNATURE_VERSION = "HMAC_SHA512_V2";
    private static final int AES_BLOCK_SIZE = 16;
    private static final byte[] ZERO_IV = new byte[AES_BLOCK_SIZE];

    private RedsysSignatureUtil() {
    }

    public static String signatureVersion() {
        return SIGNATURE_VERSION;
    }

    public static String createMerchantParameters(String merchantJson) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(merchantJson.getBytes(StandardCharsets.UTF_8));
    }

    public static String createMerchantSignature(String orderNumber, String merchantParameters, String secretKey) {
        try {
            byte[] derivedKey = deriveOperationKey(orderNumber, secretKey);
            Mac mac = Mac.getInstance(HMAC_SHA512);
            mac.init(new SecretKeySpec(derivedKey, HMAC_SHA512));
            byte[] signature = mac.doFinal(merchantParameters.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception e) {
            log.error("Failed to create Redsys merchant signature", e);
            throw new IllegalStateException("Unable to sign Redsys merchant parameters", e);
        }
    }

    public static String createNotificationSignature(String merchantParameters, String secretKey) {
        try {
            String orderNumber = extractOrderNumber(merchantParameters);
            byte[] derivedKey = deriveOperationKey(orderNumber, secretKey);
            Mac mac = Mac.getInstance(HMAC_SHA512);
            mac.init(new SecretKeySpec(derivedKey, HMAC_SHA512));
            byte[] signature = mac.doFinal(merchantParameters.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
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
        byte[] decoded = Base64.getUrlDecoder().decode(merchantParameters);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    private static byte[] deriveOperationKey(String orderNumber, String secretKey) throws Exception {
        Cipher cipher = Cipher.getInstance(AES_CBC);
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(normalizeAesKey(secretKey), AES),
                new IvParameterSpec(ZERO_IV));
        byte[] diversifiedKey = cipher.doFinal(orderNumber.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encode(diversifiedKey);
    }

    private static String extractOrderNumber(String merchantParameters) {
        String decoded = decodeMerchantParameters(merchantParameters);
        String[] keys = {"\"Ds_Order\":\"", "\"DS_ORDER\":\"", "\"Ds_Merchant_Order\":\"", "\"DS_MERCHANT_ORDER\":\""};
        for (String key : keys) {
            int start = decoded.indexOf(key);
            if (start >= 0) {
                int valueStart = start + key.length();
                int valueEnd = decoded.indexOf('"', valueStart);
                if (valueEnd > valueStart) {
                    return decoded.substring(valueStart, valueEnd);
                }
            }
        }
        throw new IllegalArgumentException("Redsys merchant parameters do not contain an order number");
    }

    private static byte[] normalizeAesKey(String secretKey) {
        String normalized = (secretKey + "0000000000000000").substring(0, AES_BLOCK_SIZE);
        return normalized.getBytes(StandardCharsets.UTF_8);
    }

}
