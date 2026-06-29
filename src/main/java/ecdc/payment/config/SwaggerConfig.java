package ecdc.payment.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Payment Service API")
                        .description("External payment service for the EDC connector. Initiates Redsys payments, " +
                                "accepts Redsys notifications, and sends payment confirmation callbacks to the connector.")
                        .version("1.0")
                        .contact(new Contact()
                                .email("support@docexploit.com")
                                .name("Developer: DocExploit"))
                        .license(new License().name("Payment Service")));
    }
}
