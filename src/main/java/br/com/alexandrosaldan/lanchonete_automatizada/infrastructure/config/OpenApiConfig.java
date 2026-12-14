package br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .components(new Components()
                        .addSecuritySchemes("basicAuth",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("basic")))
                .info(new Info()
                        .title("Lanchonete Automatizada API")
                        .version("1.0.0")
                        .description(
                                "API REST para gerenciamento de produtos, "
                                + "mesas, comandas, pedidos e pagamentos "
                                + "de uma lanchonete automatizada."
                        ));
    }
}
