package com.sd.tech.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class BedrockConfig {

    @Value("${aws.bedrock.region}")
    private String region;

    @Value("${aws.bedrock.api-key}")
    private String apiKey;

    @Bean
    public RestClient bedrockRestClient() {

        return RestClient.builder()
                .baseUrl("https://bedrock-runtime."
                        + region + ".amazonaws.com")
                .defaultHeader("Authorization",
                        "Bearer " + apiKey)
                .defaultHeader("Content-Type",
                        "application/json")
                .build();
    }
}