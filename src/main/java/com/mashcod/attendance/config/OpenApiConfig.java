package com.mashcod.attendance.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .addServersItem(new Server().url("/api/v1").description("API server"))
                .info(new Info()
                        .title("MASHCOD Face Attendance API")
                        .version("1.0.0")
                        .description("Backend API for MASHCOD Face Attendance demo - Milestone 1"));
    }
}
