package com.example.interview_backend.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.nio.charset.StandardCharsets;

@Configuration
public class AiConfig {

    @Value("classpath:prompts/system-default-v1.st")
    private Resource defaultSystemPrompt;

    @Bean
    public ChatClient chatClient(ChatClient.Builder builder) {
        return builder
                .defaultSystem(s -> s.text(defaultSystemPrompt, StandardCharsets.UTF_8))
                .build();
    }
}
