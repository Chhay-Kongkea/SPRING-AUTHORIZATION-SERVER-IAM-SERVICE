
package kh.edu.istad.common.swagger.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.autoconfigure.AutoConfiguration;

@AutoConfiguration
@OpenAPIDefinition(
        info = @Info(
                title = "ISTAD ITE PLATFORM - IAM Service",
                description = "IAM Service is an Identity and Access Management service built with " +
                        "Spring Authorization Server, providing secure authentication, authorization, " +
                        "OAuth 2.1, and OpenID Connect 1.0 support.",
                version = "1.0.0"
        ),
        security = {
                @SecurityRequirement(name = "bearerAuth")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Enter the access token obtained after logging in."
)
public class OpenApiConfig {

}