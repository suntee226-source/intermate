package com.example.interview_backend.common.ai;

import com.example.interview_backend.common.ai.dto.AiTestRequest;
import com.example.interview_backend.common.ai.dto.AiTestResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@Profile("local")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiTestController {

    private final AiChatService aiChatService;

    @PostMapping("/test")
    public AiTestResponse test(@Valid @RequestBody AiTestRequest request) {
        return new AiTestResponse(aiChatService.chat(request.message()));
    }
}
