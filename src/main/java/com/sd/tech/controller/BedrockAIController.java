package com.sd.tech.controller;


import org.springframework.web.bind.annotation.*;

import com.sd.tech.service.BedrockService;
import com.sd.tech.student.dto.AIRequest;
import com.sd.tech.student.dto.AIResponse;

@RestController
@RequestMapping("/api/ai")
public class BedrockAIController {

    private final BedrockService bedrockService;

    public BedrockAIController(BedrockService bedrockService) {
        this.bedrockService = bedrockService;
    }

    @PostMapping("/ask")
    public AIResponse askAI(@RequestBody AIRequest request) {

        String result = bedrockService.generateResponse(
                request.prompt());

        return new AIResponse(result);
    }
}