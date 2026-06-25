package ecdc.payment.domain.dto;

import ecdc.payment.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;

@Data
@Builder
public class ConnectorPaymentNotificationDto {
    private String event;
    private String orderNumber;
    private PaymentStatus paymentStatus;
    private boolean verified;
    private String assetId;
    private String contractNegotiationId;
    private String consumerId;
    private String providerId;
    private BigDecimal amount;
    private String currency;
    private String redsysResponseCode;
    private String redsysAuthorisationCode;
    private boolean simulated;
    private ZonedDateTime confirmedAt;
}
