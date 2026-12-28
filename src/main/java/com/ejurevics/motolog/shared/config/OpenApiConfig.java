package com.ejurevics.motolog.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {

    @Bean
    OpenAPI motoLogOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Moto Log API")
                .description("API para registrar e consultar a manutenção de uma moto.")
                .version("0.1.0")
                .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")));
    }
}
