package ecdc.payment.domain.dto;

import ecdc.payment.enums.PaymentStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Data
@Builder
public class PaymentDto {
    private UUID id;
    private String orderNumber;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus paymentStatus;
    private String assetId;
    private String contractNegotiationId;
    private String consumerId;
    private String providerId;
    private String description;
    private String redsysAuthorisationCode;
    private String redsysResponseCode;
    private String redirectUrl;
    private String notificationUrl;
    private String connectorCallbackUrl;
    private boolean connectorNotified;
    private ZonedDateTime connectorNotifiedAt;
    private String connectorNotificationError;
    private String returnUrlOk;
    private String returnUrlKo;
    private boolean simulated;
    private ZonedDateTime createdAt;
    private ZonedDateTime updatedAt;
}
