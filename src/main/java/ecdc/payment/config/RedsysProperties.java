package ecdc.payment.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties("redsys")
public class RedsysProperties {
    private boolean simulationEnabled = true;
    private String merchantCode;
    private String terminal;
    private String secretKey;
    private String currency = "978";
    private String transactionType = "0";
    private String redirectUrl;
    private String restUrl;
    private String notificationUrl;
    private boolean autoConfirmSimulatedPayments = true;
    private long autoConfirmDelayMs = 2000;
}
