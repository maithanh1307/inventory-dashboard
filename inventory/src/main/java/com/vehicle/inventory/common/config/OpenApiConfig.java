package com.vehicle.inventory.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventoryOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Intelligent Inventory Dashboard API")
                .description("Dealership vehicle stock, aging stock identification (over 90 days) "
                        + "and manager actions for aging vehicles.")
                .version("v1"));
    }
}
