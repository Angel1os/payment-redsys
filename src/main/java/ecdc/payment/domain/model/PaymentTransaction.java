package ecdc.payment.domain.model;

import ecdc.payment.domain.dto.PaymentDto;
import ecdc.payment.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.UUID;

@Entity
@Table(
        name = "payment_transaction",
        indexes = {
                @Index(name = "idx_payment_asset_id", columnList = "asset_id"),
                @Index(name = "idx_payment_negotiation_id", columnList = "contract_negotiation_id"),
                @Index(name = "idx_payment_status", columnList = "payment_status")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_payment_order_number", columnNames = "order_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @Column(name = "order_number", nullable = false, length = 64)
    private String orderNumber;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 32)
    private PaymentStatus paymentStatus;

    @Column(name = "asset_id", nullable = false)
    private String assetId;

    @Column(name = "contract_negotiation_id")
    private String contractNegotiationId;

    @Column(name = "consumer_id")
    private String consumerId;

    @Column(name = "provider_id")
    private String providerId;

    @Column(length = 1000)
    private String description;

    @Column(name = "redsys_authorisation_code", length = 64)
    private String redsysAuthorisationCode;

    @Column(name = "redsys_response_code", length = 16)
    private String redsysResponseCode;

    @Column(name = "merchant_parameters", columnDefinition = "TEXT")
    private String merchantParameters;

    @Column(name = "redirect_url", length = 1024)
    private String redirectUrl;

    @Column(name = "notification_url", length = 1024)
    private String notificationUrl;

    @Column(name = "connector_callback_url", length = 1024)
    private String connectorCallbackUrl;

    @Column(name = "connector_notified", nullable = false)
    private boolean connectorNotified;

    @Column(name = "connector_notified_at")
    private ZonedDateTime connectorNotifiedAt;

    @Column(name = "connector_notification_error", length = 2000)
    private String connectorNotificationError;

    @Column(name = "return_url_ok", length = 1024)
    private String returnUrlOk;

    @Column(name = "return_url_ko", length = 1024)
    private String returnUrlKo;

    @Column(nullable = false)
    private boolean simulated;

    @Column(name = "created_at", nullable = false)
    private ZonedDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private ZonedDateTime updatedAt;

    @PrePersist
    void onCreate() {
        ZonedDateTime now = ZonedDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = ZonedDateTime.now();
    }

    public PaymentDto toDto() {
        return PaymentDto.builder()
                .id(id)
                .orderNumber(orderNumber)
                .amount(amount)
                .currency(currency)
                .paymentStatus(paymentStatus)
                .assetId(assetId)
                .contractNegotiationId(contractNegotiationId)
                .consumerId(consumerId)
                .providerId(providerId)
                .description(description)
                .redsysAuthorisationCode(redsysAuthorisationCode)
                .redsysResponseCode(redsysResponseCode)
                .redirectUrl(redirectUrl)
                .notificationUrl(notificationUrl)
                .connectorCallbackUrl(connectorCallbackUrl)
                .connectorNotified(connectorNotified)
                .connectorNotifiedAt(connectorNotifiedAt)
                .connectorNotificationError(connectorNotificationError)
                .returnUrlOk(returnUrlOk)
                .returnUrlKo(returnUrlKo)
                .simulated(simulated)
                .createdAt(createdAt)
                .updatedAt(updatedAt)
                .build();
    }
}
