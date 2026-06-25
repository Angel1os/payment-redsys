package ecdc.payment.external;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import ecdc.payment.config.RedsysProperties;
import ecdc.payment.domain.model.PaymentTransaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.Map;

import static ecdc.payment.external.RedsysSignatureUtil.createMerchantParameters;
import static ecdc.payment.external.RedsysSignatureUtil.createMerchantSignature;
import static ecdc.payment.external.RedsysSignatureUtil.isValidNotificationSignature;
import static ecdc.payment.external.RedsysSignatureUtil.signatureVersion;
import static ecdc.payment.utility.AppUtils.toRedsysAmount;
import static org.springframework.http.HttpStatus.BAD_GATEWAY;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedsysService {

    private final RedsysProperties redsysProperties;
    private final RedsysSimulations redsysSimulations;
    private final ExternalServiceUtil externalServiceUtil;
    private final ObjectMapper objectMapper;

    public Map<String, String> initiatePayment(PaymentTransaction payment) {
        if (redsysProperties.isSimulationEnabled()) {
            log.info("Using Redsys simulation for order {}", payment.getOrderNumber());
            return redsysSimulations.initiatePayment(payment);
        }
        return initiateLivePayment(payment);
    }

    public Map<String, Object> queryPayment(PaymentTransaction payment) {
        if (redsysProperties.isSimulationEnabled()) {
            log.info("Using Redsys simulation query for order {}", payment.getOrderNumber());
            return redsysSimulations.queryPayment(payment);
        }
        return queryLivePayment(payment);
    }

    public Map<String, Object> processNotification(String signatureVersion,
                                                   String merchantParameters,
                                                   String signature) {
        if (!signatureVersion().equals(signatureVersion)) {
            throw new ResponseStatusException(UNAUTHORIZED, "Unsupported Redsys signature version");
        }

        if (!isValidNotificationSignature(merchantParameters, signature, redsysProperties.getSecretKey())) {
            throw new ResponseStatusException(UNAUTHORIZED, "Invalid Redsys notification signature");
        }

        try {
            String decoded = RedsysSignatureUtil.decodeMerchantParameters(merchantParameters);
            return objectMapper.readValue(decoded, new TypeReference<>() {
            });
        } catch (Exception e) {
            throw new ResponseStatusException(BAD_GATEWAY, "Unable to decode Redsys notification payload");
        }
    }

    public Map<String, String> buildSimulatedSuccessNotification(PaymentTransaction payment) {
        return redsysSimulations.buildSuccessfulNotification(payment);
    }

    private Map<String, String> initiateLivePayment(PaymentTransaction payment) {
        String merchantJson = buildRedirectMerchantJson(payment);
        String merchantParameters = createMerchantParameters(merchantJson);
        String signature = createMerchantSignature(payment.getOrderNumber(), merchantParameters, redsysProperties.getSecretKey());

        Map<String, String> mapped = new LinkedHashMap<>();
        mapped.put("Ds_SignatureVersion", signatureVersion());
        mapped.put("Ds_MerchantParameters", merchantParameters);
        mapped.put("Ds_Signature", signature);
        mapped.put("redirectUrl", redsysProperties.getRedirectUrl());
        mapped.put("simulated", "false");
        return mapped;
    }

    private Map<String, Object> queryLivePayment(PaymentTransaction payment) {
        Map<String, Object> requestBody = buildRestRequest(payment, "3");
        return externalServiceUtil.makeRequestForMap(
                HttpMethod.POST,
                "Redsys",
                redsysProperties.getRestUrl(),
                requestBody,
                false
        );
    }

    private Map<String, Object> buildRestRequest(PaymentTransaction payment, String transactionType) {
        String merchantJson = """
                {
                  "DS_MERCHANT_AMOUNT":"%s",
                  "DS_MERCHANT_ORDER":"%s",
                  "DS_MERCHANT_MERCHANTCODE":"%s",
                  "DS_MERCHANT_CURRENCY":"%s",
                  "DS_MERCHANT_TRANSACTIONTYPE":"%s",
                  "DS_MERCHANT_TERMINAL":"%s"
                }
                """.formatted(
                toRedsysAmount(payment.getAmount().toPlainString()),
                payment.getOrderNumber(),
                redsysProperties.getMerchantCode(),
                payment.getCurrency(),
                transactionType,
                redsysProperties.getTerminal()
        ).replaceAll("\\s+", "");

        String merchantParameters = createMerchantParameters(merchantJson);
        String signature = createMerchantSignature(payment.getOrderNumber(), merchantParameters, redsysProperties.getSecretKey());

        Map<String, Object> request = new LinkedHashMap<>();
        request.put("Ds_SignatureVersion", signatureVersion());
        request.put("Ds_MerchantParameters", merchantParameters);
        request.put("Ds_Signature", signature);
        return request;
    }

    private String buildRedirectMerchantJson(PaymentTransaction payment) {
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
                payment.getNotificationUrl(),
                payment.getReturnUrlOk() != null ? payment.getReturnUrlOk() : "",
                payment.getReturnUrlKo() != null ? payment.getReturnUrlKo() : "",
                payment.getDescription() != null ? payment.getDescription() : "EDC asset payment"
        ).replaceAll("\\s+", "");
    }

    private String signatureVersion() {
        return RedsysSignatureUtil.signatureVersion();
    }
}
