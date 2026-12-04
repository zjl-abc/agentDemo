package com.example.demo.controller;

import com.example.demo.Service.TokenUsageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/demo/usage")
public class UsageController {

    private final TokenUsageService usageService;

    public UsageController(TokenUsageService usageService) {
        this.usageService = usageService;
    }

    @GetMapping
    public Map<String, Object> today() {
        return usageService.today();
    }
}