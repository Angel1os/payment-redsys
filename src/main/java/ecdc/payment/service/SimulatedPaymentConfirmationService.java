package ecdc.payment.service;

import ecdc.payment.config.RedsysProperties;
import ecdc.payment.repository.PaymentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class SimulatedPaymentConfirmationService {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final RedsysProperties redsysProperties;

    public SimulatedPaymentConfirmationService(@Lazy PaymentService paymentService,
                                               PaymentRepository paymentRepository,
                                               RedsysProperties redsysProperties) {
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.redsysProperties = redsysProperties;
    }

    @Async
    public void scheduleAutoConfirmation(String orderNumber) {
        try {
            Thread.sleep(Math.max(redsysProperties.getAutoConfirmDelayMs(), 0));
            if (paymentRepository.findByOrderNumber(orderNumber).isPresent()) {
                log.info("Auto-confirming simulated Redsys payment for order {}", orderNumber);
                paymentService.simulateConfirmation(orderNumber);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Simulated payment auto-confirmation interrupted for order {}", orderNumber);
        } catch (Exception e) {
            log.error("Failed to auto-confirm simulated payment for order {}", orderNumber, e);
        }
    }
}
