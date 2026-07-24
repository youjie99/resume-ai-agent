package com.resumeai.server.controller;

import com.resumeai.common.dto.ChatRequest;
import com.resumeai.common.dto.ChatResponse;
import com.resumeai.common.result.Result;
import com.resumeai.server.service.AgentRouterService;
import org.springframework.web.bind.annotation.*;
import com.resumeai.server.utils.InputGuard;

@RestController
@RequestMapping("/chat")
public class ChatController {
    private final AgentRouterService routerService;

    public ChatController(AgentRouterService routerService) {
        this.routerService = routerService;
    }

    @PostMapping
    public Result<ChatResponse> chat(@RequestBody ChatRequest request) {
        InputGuard.maxLength(request.getMessage(), 8_000, "\u5bf9\u8bdd");
        InputGuard.maxLength(request.getJd(), 30_000, "JD");
        return Result.success(routerService.chat(request));
    }
}
