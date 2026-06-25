package ecdc.payment.service;

import ecdc.payment.config.PaymentConnectorProperties;
import ecdc.payment.domain.dto.ConnectorPaymentNotificationDto;
import ecdc.payment.domain.model.PaymentTransaction;
import ecdc.payment.enums.PaymentStatus;
import ecdc.payment.external.ExternalServiceUtil;
import ecdc.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.ZonedDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConnectorNotificationService {

    private final ExternalServiceUtil externalServiceUtil;
    private final PaymentRepository paymentRepository;
    private final PaymentConnectorProperties connectorProperties;

    @Async
    public void notifyConnectorAsync(PaymentTransaction payment) {
        notifyConnector(payment.getId());
    }

    public void notifyConnector(java.util.UUID paymentId) {
        PaymentTransaction payment = paymentRepository.findById(paymentId).orElse(null);
        if (payment == null) {
            log.warn("Skipping connector notification; payment {} not found", paymentId);
            return;
        }

        if (!StringUtils.hasText(payment.getConnectorCallbackUrl())) {
            log.warn("Skipping connector notification for order {}; connectorCallbackUrl is missing", payment.getOrderNumber());
            return;
        }

        if (payment.isConnectorNotified()) {
            log.info("Connector already notified for order {}", payment.getOrderNumber());
            return;
        }

        if (payment.getPaymentStatus() == PaymentStatus.PENDING) {
            log.info("Skipping connector notification for pending order {}", payment.getOrderNumber());
            return;
        }

        if (payment.getPaymentStatus() == PaymentStatus.FAILED && !connectorProperties.isNotifyOnFailure()) {
            log.info("Skipping connector failure notification for order {}", payment.getOrderNumber());
            return;
        }

        ConnectorPaymentNotificationDto payload = buildPayload(payment);
        int attempts = Math.max(connectorProperties.getMaxRetryAttempts(), 1);
        Exception lastError = null;

        for (int attempt = 1; attempt <= attempts; attempt++) {
            try {
                externalServiceUtil.postJson("EDC Connector", payment.getConnectorCallbackUrl(), payload);
                payment.setConnectorNotified(true);
                payment.setConnectorNotifiedAt(ZonedDateTime.now());
                payment.setConnectorNotificationError(null);
                paymentRepository.save(payment);
                log.info("Connector notified for order {} at {}", payment.getOrderNumber(), payment.getConnectorCallbackUrl());
                return;
            } catch (Exception ex) {
                lastError = ex;
                log.warn("Connector notification attempt {}/{} failed for order {}: {}",
                        attempt, attempts, payment.getOrderNumber(), ex.getMessage());
                sleepBeforeRetry();
            }
        }

        payment.setConnectorNotificationError(lastError != null ? truncate(lastError.getMessage(), 2000) : "Unknown error");
        paymentRepository.save(payment);
        log.error("Failed to notify connector for order {} after {} attempts", payment.getOrderNumber(), attempts);
    }

    private ConnectorPaymentNotificationDto buildPayload(PaymentTransaction payment) {
        return ConnectorPaymentNotificationDto.builder()
                .event(resolveEvent(payment.getPaymentStatus()))
                .orderNumber(payment.getOrderNumber())
                .paymentStatus(payment.getPaymentStatus())
                .verified(payment.getPaymentStatus() == PaymentStatus.PAID)
                .assetId(payment.getAssetId())
                .contractNegotiationId(payment.getContractNegotiationId())
                .consumerId(payment.getConsumerId())
                .providerId(payment.getProviderId())
                .amount(payment.getAmount())
                .currency(payment.getCurrency())
                .redsysResponseCode(payment.getRedsysResponseCode())
                .redsysAuthorisationCode(payment.getRedsysAuthorisationCode())
                .simulated(payment.isSimulated())
                .confirmedAt(payment.getUpdatedAt())
                .build();
    }

    private String resolveEvent(PaymentStatus status) {
        return switch (status) {
            case PAID, AUTHORIZED -> "PAYMENT_CONFIRMED";
            case FAILED, CANCELLED -> "PAYMENT_FAILED";
            default -> "PAYMENT_UPDATED";
        };
    }

    private void sleepBeforeRetry() {
        try {
            Thread.sleep(Math.max(connectorProperties.getRetryDelayMs(), 0));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}
