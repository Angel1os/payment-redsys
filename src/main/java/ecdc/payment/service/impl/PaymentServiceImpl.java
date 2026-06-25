package ecdc.payment.service.impl;

import ecdc.payment.config.RedsysProperties;
import ecdc.payment.domain.dto.PaymentDto;
import ecdc.payment.domain.dto.PaymentInitiationDto;
import ecdc.payment.domain.model.PaymentTransaction;
import ecdc.payment.domain.request.CreatePaymentRequest;
import ecdc.payment.domain.request.RedsysNotificationRequest;
import ecdc.payment.enums.PaymentStatus;
import ecdc.payment.enums.StatusCode;
import ecdc.payment.external.RedsysService;
import ecdc.payment.record.Response;
import ecdc.payment.repository.PaymentRepository;
import ecdc.payment.service.ConnectorNotificationService;
import ecdc.payment.service.PaymentService;
import ecdc.payment.service.SimulatedPaymentConfirmationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static ecdc.payment.utility.AppConstants.*;
import static ecdc.payment.utility.AppUtils.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final RedsysService redsysService;
    private final RedsysProperties redsysProperties;
    private final SimulatedPaymentConfirmationService simulatedPaymentConfirmationService;
    private final ConnectorNotificationService connectorNotificationService;

    @Override
    @Transactional
    public ResponseEntity<Response> initiatePayment(CreatePaymentRequest request) {
        if (request.getContractNegotiationId() != null && !request.getContractNegotiationId().isBlank()) {
            Optional<PaymentTransaction> existing = paymentRepository
                    .findByContractNegotiationId(request.getContractNegotiationId());
            if (existing.isPresent() && existing.get().getPaymentStatus() == PaymentStatus.PAID) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Payment already completed for contract negotiation " + request.getContractNegotiationId());
            }
        }

        PaymentTransaction payment = PaymentTransaction.builder()
                .orderNumber(generateOrderNumber())
                .amount(new BigDecimal(request.getAmount()))
                .currency(resolveCurrency(request.getCurrency()))
                .paymentStatus(PaymentStatus.PENDING)
                .assetId(request.getAssetId())
                .contractNegotiationId(request.getContractNegotiationId())
                .consumerId(request.getConsumerId())
                .providerId(request.getProviderId())
                .description(request.getDescription())
                .connectorCallbackUrl(request.getConnectorCallbackUrl())
                .notificationUrl(firstNonBlank(request.getNotificationUrl(), redsysProperties.getNotificationUrl()))
                .returnUrlOk(request.getReturnUrlOk())
                .returnUrlKo(request.getReturnUrlKo())
                .simulated(redsysProperties.isSimulationEnabled())
                .build();

        payment = paymentRepository.save(payment);

        Map<String, String> redsysResponse = redsysService.initiatePayment(payment);
        payment.setMerchantParameters(redsysResponse.get("Ds_MerchantParameters"));
        payment.setRedirectUrl(redsysResponse.get("redirectUrl"));
        payment = paymentRepository.save(payment);

        PaymentInitiationDto initiationDto = PaymentInitiationDto.builder()
                .orderNumber(payment.getOrderNumber())
                .paymentStatus(payment.getPaymentStatus().name())
                .redirectUrl(payment.getRedirectUrl())
                .dsMerchantParameters(redsysResponse.get("Ds_MerchantParameters"))
                .dsSignature(redsysResponse.get("Ds_Signature"))
                .dsSignatureVersion(redsysResponse.get("Ds_SignatureVersion"))
                .connectorCallbackUrl(payment.getConnectorCallbackUrl())
                .simulated(Boolean.parseBoolean(String.valueOf(redsysResponse.getOrDefault("simulated", "false"))))
                .verified(false)
                .build();

        if (redsysProperties.isSimulationEnabled() && redsysProperties.isAutoConfirmSimulatedPayments()) {
            simulatedPaymentConfirmationService.scheduleAutoConfirmation(payment.getOrderNumber());
        }

        return getResponse(SAVED_MESSAGE, HttpStatus.CREATED, StatusCode.SUCCESS, initiationDto).toResponseEntity();
    }

    @Override
    public ResponseEntity<Response> findByOrderNumber(String orderNumber) {
        PaymentTransaction payment = paymentRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NO_RECORD_FOUND));
        return getResponse(FETCH_SUCCESS_MESSAGE_BY_ID, HttpStatus.OK, StatusCode.SUCCESS, payment.toDto())
                .toResponseEntity();
    }

    @Override
    public ResponseEntity<Response> queryPaymentStatus(String orderNumber) {
        PaymentTransaction payment = paymentRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NO_RECORD_FOUND));

        Map<String, Object> redsysStatus = redsysService.queryPayment(payment);
        Map<String, Object> payload = new HashMap<>();
        payload.put("payment", payment.toDto());
        payload.put("redsys", redsysStatus);
        payload.put("verified", payment.getPaymentStatus() == PaymentStatus.PAID);

        return getResponse(FETCH_SUCCESS_MESSAGE_BY_ID, HttpStatus.OK, StatusCode.SUCCESS, payload)
                .toResponseEntity();
    }

    @Override
    public ResponseEntity<Response> findAll(Map<String, String> queryParams) {
        Page<PaymentTransaction> page = paymentRepository.findAll(getPageRequest(queryParams));
        return buildPageResponse(page, PaymentTransaction::toDto).toResponseEntity();
    }

    @Override
    @Transactional
    public ResponseEntity<Response> processRedsysNotification(RedsysNotificationRequest request) {
        Map<String, Object> notification = redsysService.processNotification(
                request.getDsSignatureVersion(),
                request.getDsMerchantParameters(),
                request.getDsSignature()
        );

        String orderNumber = String.valueOf(notification.getOrDefault("Ds_Order", notification.get("DS_ORDER")));
        PaymentTransaction payment = paymentRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NO_RECORD_FOUND));

        String responseCode = String.valueOf(notification.getOrDefault("Ds_Response", notification.get("DS_RESPONSE")));
        payment.setRedsysResponseCode(responseCode);
        payment.setMerchantParameters(request.getDsMerchantParameters());

        if ("0000".equals(responseCode) || "0900".equals(responseCode)) {
            payment.setPaymentStatus(PaymentStatus.PAID);
            Object authCode = notification.getOrDefault("Ds_AuthorisationCode", notification.get("DS_AUTHORISATIONCODE"));
            payment.setRedsysAuthorisationCode(authCode != null ? authCode.toString() : null);
        } else {
            payment.setPaymentStatus(PaymentStatus.FAILED);
        }

        paymentRepository.save(payment);

        connectorNotificationService.notifyConnectorAsync(payment);

        PaymentDto dto = payment.toDto();
        return getResponse(NOTIFICATION_PROCESSED, HttpStatus.OK, StatusCode.SUCCESS, dto).toResponseEntity();
    }

    @Override
    @Transactional
    public ResponseEntity<Response> simulateConfirmation(String orderNumber) {
        if (!redsysProperties.isSimulationEnabled()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Simulation endpoint is only available when redsys.simulation-enabled=true");
        }

        PaymentTransaction payment = paymentRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, NO_RECORD_FOUND));

        Map<String, String> notification = redsysService.buildSimulatedSuccessNotification(payment);
        RedsysNotificationRequest request = new RedsysNotificationRequest();
        request.setDsSignatureVersion(notification.get("Ds_SignatureVersion"));
        request.setDsMerchantParameters(notification.get("Ds_MerchantParameters"));
        request.setDsSignature(notification.get("Ds_Signature"));

        return processRedsysNotification(request);
    }

    private String resolveCurrency(String currency) {
        if (currency == null || currency.isBlank()) {
            return redsysProperties.getCurrency();
        }
        return switch (currency.toUpperCase()) {
            case "EUR" -> "978";
            case "USD" -> "840";
            case "GBP" -> "826";
            default -> currency;
        };
    }

    private String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        return fallback;
    }
}
