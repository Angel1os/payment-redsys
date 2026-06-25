package ecdc.payment.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    @Bean
    public OpenAPI customOpenAPI() {
        String tokenUrl = issuerUri + "/protocol/openid-connect/token";

        Scopes passwordScopes = new Scopes();
        passwordScopes.addString("openid", "OpenID Connect scope");
        passwordScopes.addString("profile", "User profile information");
        passwordScopes.addString("email", "User email address");

        Scopes clientCredentialsScopes = new Scopes();
        clientCredentialsScopes.addString("openid", "OpenID Connect scope");

        return new OpenAPI()
                .info(new Info()
                        .title("Payment Service API")
                        .description("External payment service for the EDC connector. Initiates Redsys payments, " +
                                "accepts Redsys notifications, and exposes payment status queries for asset access gating.")
                        .version("1.0")
                        .contact(new Contact()
                                .email("support@docexploit.com")
                                .name("Developer: DocExploit"))
                        .license(new License().name("Payment Service")))
                .addSecurityItem(new SecurityRequirement().addList("OAuth2"))
                .components(new Components()
                        .addSecuritySchemes("OAuth2", new SecurityScheme()
                                .type(SecurityScheme.Type.OAUTH2)
                                .description("OAuth2 authentication with Keycloak.")
                                .flows(new OAuthFlows()
                                        .password(new OAuthFlow()
                                                .tokenUrl(tokenUrl)
                                                .refreshUrl(tokenUrl)
                                                .scopes(passwordScopes))
                                        .clientCredentials(new OAuthFlow()
                                                .tokenUrl(tokenUrl)
                                                .scopes(clientCredentialsScopes)))));
    }
}
