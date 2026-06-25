package ecdc.payment.repository;

import ecdc.payment.domain.model.PaymentTransaction;
import ecdc.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<PaymentTransaction, UUID> {

    Optional<PaymentTransaction> findByOrderNumber(String orderNumber);

    Optional<PaymentTransaction> findByContractNegotiationId(String contractNegotiationId);

    List<PaymentTransaction> findByAssetIdAndPaymentStatus(String assetId, PaymentStatus paymentStatus);
}
