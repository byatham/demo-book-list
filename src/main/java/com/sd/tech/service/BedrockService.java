package com.sd.tech.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@Service
public class BedrockService {

    private final RestClient bedrockRestClient;

    @Value("${aws.bedrock.model-id}")
    private String modelId;

    public BedrockService(RestClient bedrockRestClient) {
        this.bedrockRestClient = bedrockRestClient;
    }

    public String generateResponse(String prompt) {

        Map<String, Object> requestBody = Map.of(
            "messages", List.of(
                Map.of(
                    "role", "user",
                    "content", List.of(
                        Map.of("text", prompt)
                    )
                )
            ),
            "inferenceConfig", Map.of(
                "maxTokens", 500,
                "temperature", 0.5
            )
        );

        JsonNode response = bedrockRestClient.post()
                .uri("/model/{modelId}/converse", modelId)
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new IllegalStateException(
                    "Empty response from AWS Bedrock");
        }

        return response.path("output")
                .path("message")
                .path("content")
                .path(0)
                .path("text")
                .asText();
    }
}