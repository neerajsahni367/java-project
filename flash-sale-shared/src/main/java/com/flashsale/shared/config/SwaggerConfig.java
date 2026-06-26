package com.flashsale.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI flashSaleOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Flash Sale API")
                        .description("API documentation for the Modular Monolith Flash Sale System")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Development Team")
                                .email("dev@flashsale.com")));
    }
}
