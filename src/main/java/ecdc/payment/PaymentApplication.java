package ecdc.payment;

import ecdc.payment.config.PaymentConnectorProperties;
import ecdc.payment.config.PaymentSecurityProperties;
import ecdc.payment.config.RedsysProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.client.RestTemplate;

@SpringBootApplication
@EnableConfigurationProperties({RedsysProperties.class, PaymentSecurityProperties.class, PaymentConnectorProperties.class})
public class PaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }

    @Bean
    RestTemplate restTemplate() {
        return new RestTemplate();
    }
}
