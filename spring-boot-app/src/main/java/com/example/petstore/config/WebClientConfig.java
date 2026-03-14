package com.example.petstore.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${petstore.base-url:https://petstore3.swagger.io/api/v3}")
    private String petstoreBaseUrl;

    @Bean
    public WebClient petstoreWebClient() {
        return WebClient.builder()
                .baseUrl(petstoreBaseUrl)
                .defaultHeader("Accept", "application/json")
                .build();
    }
}
