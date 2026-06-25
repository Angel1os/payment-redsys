package ecdc.payment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("payment.connector")
public class PaymentConnectorProperties {
    private boolean notifyOnFailure = true;
    private int maxRetryAttempts = 3;
    private long retryDelayMs = 1000;
}
