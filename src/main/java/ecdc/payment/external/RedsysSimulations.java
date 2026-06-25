package ecdc.payment.external;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ecdc.payment.config.RedsysProperties;
import ecdc.payment.domain.model.PaymentTransaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

import static ecdc.payment.external.RedsysSignatureUtil.createMerchantParameters;
import static ecdc.payment.external.RedsysSignatureUtil.createMerchantSignature;
import static ecdc.payment.external.RedsysSignatureUtil.createNotificationSignature;
import static ecdc.payment.external.RedsysSignatureUtil.signatureVersion;
import static ecdc.payment.utility.AppUtils.toRedsysAmount;

@Component
@RequiredArgsConstructor
@Slf4j
public class RedsysSimulations {

    private final RedsysProperties redsysProperties;
    private final ObjectMapper objectMapper;

    public Map<String, String> initiatePayment(PaymentTransaction payment) {
        String merchantJson = buildMerchantJson(payment, redsysProperties.getNotificationUrl());
        String merchantParameters = createMerchantParameters(merchantJson);
        String signature = createMerchantSignature(payment.getOrderNumber(), merchantParameters, redsysProperties.getSecretKey());

        Map<String, String> response = new LinkedHashMap<>();
        response.put("Ds_SignatureVersion", signatureVersion());
        response.put("Ds_MerchantParameters", merchantParameters);
        response.put("Ds_Signature", signature);
        response.put("redirectUrl", redsysProperties.getRedirectUrl());
        response.put("simulated", "true");
        return response;
    }

    public Map<String, Object> queryPayment(PaymentTransaction payment) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("Ds_Response", mapStatusToResponseCode(payment.getPaymentStatus().name()));
        response.put("Ds_Order", payment.getOrderNumber());
        response.put("Ds_Amount", toRedsysAmount(payment.getAmount().toPlainString()));
        response.put("Ds_Currency", payment.getCurrency());
        response.put("Ds_AuthorisationCode", payment.getRedsysAuthorisationCode());
        response.put("Ds_TransactionType", redsysProperties.getTransactionType());
        response.put("simulated", true);
        return response;
    }

    public Map<String, String> buildSuccessfulNotification(PaymentTransaction payment) {
        String merchantJson = buildNotificationJson(payment, "0000", "123456");
        String merchantParameters = createMerchantParameters(merchantJson);
        String signature = createNotificationSignature(merchantParameters, redsysProperties.getSecretKey());

        Map<String, String> notification = new LinkedHashMap<>();
        notification.put("Ds_SignatureVersion", signatureVersion());
        notification.put("Ds_MerchantParameters", merchantParameters);
        notification.put("Ds_Signature", signature);
        return notification;
    }

    public Map<String, Object> parseNotification(String merchantParameters) {
        try {
            String decoded = RedsysSignatureUtil.decodeMerchantParameters(merchantParameters);
            return objectMapper.readValue(decoded, new TypeReference<>() {
            });
        } catch (Exception e) {
            log.error("Failed to parse simulated Redsys notification", e);
            throw new IllegalArgumentException("Invalid Redsys merchant parameters", e);
        }
    }

    private String buildMerchantJson(PaymentTransaction payment, String notificationUrl) {
        return """
                {
                  "DS_MERCHANT_AMOUNT":"%s",
                  "DS_MERCHANT_ORDER":"%s",
                  "DS_MERCHANT_MERCHANTCODE":"%s",
                  "DS_MERCHANT_CURRENCY":"%s",
                  "DS_MERCHANT_TRANSACTIONTYPE":"%s",
                  "DS_MERCHANT_TERMINAL":"%s",
                  "DS_MERCHANT_MERCHANTURL":"%s",
                  "DS_MERCHANT_URLOK":"%s",
                  "DS_MERCHANT_URLKO":"%s",
                  "DS_MERCHANT_PRODUCTDESCRIPTION":"%s"
                }
                """.formatted(
                toRedsysAmount(payment.getAmount().toPlainString()),
                payment.getOrderNumber(),
                redsysProperties.getMerchantCode(),
                payment.getCurrency(),
                redsysProperties.getTransactionType(),
                redsysProperties.getTerminal(),
                notificationUrl,
                payment.getReturnUrlOk() != null ? payment.getReturnUrlOk() : "",
                payment.getReturnUrlKo() != null ? payment.getReturnUrlKo() : "",
                payment.getDescription() != null ? payment.getDescription() : "EDC asset payment"
        ).replaceAll("\\s+", "");
    }

    private String buildNotificationJson(PaymentTransaction payment, String responseCode, String authCode) {
        return """
                {
                  "Ds_Date":"20/06/2026",
                  "Ds_Hour":"12:00",
                  "Ds_Amount":"%s",
                  "Ds_Currency":"%s",
                  "Ds_Order":"%s",
                  "Ds_MerchantCode":"%s",
                  "Ds_Terminal":"%s",
                  "Ds_Response":"%s",
                  "Ds_AuthorisationCode":"%s",
                  "Ds_TransactionType":"%s"
                }
                """.formatted(
                toRedsysAmount(payment.getAmount().toPlainString()),
                payment.getCurrency(),
                payment.getOrderNumber(),
                redsysProperties.getMerchantCode(),
                redsysProperties.getTerminal(),
                responseCode,
                authCode,
                redsysProperties.getTransactionType()
        ).replaceAll("\\s+", "");
    }

    private String mapStatusToResponseCode(String status) {
        return switch (status) {
            case "PAID", "AUTHORIZED" -> "0000";
            case "PENDING" -> "9999";
            case "FAILED", "CANCELLED" -> "0184";
            default -> "9999";
        };
    }
}
