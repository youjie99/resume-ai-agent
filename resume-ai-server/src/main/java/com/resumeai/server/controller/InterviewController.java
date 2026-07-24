package com.resumeai.server.controller;

import com.resumeai.common.dto.InterviewReport;
import com.resumeai.common.dto.InterviewSession;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.common.result.Result;
import com.resumeai.server.service.InterviewService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.List;
import com.resumeai.server.entity.InterviewRecord;
import com.resumeai.server.utils.InputGuard;

@RestController
@RequestMapping("/interview")
public class InterviewController {
    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping("/sessions")
    public Result<InterviewSession> create(@RequestBody Map<String, Object> request) {
        Object id = request.get("resumeId");
        String jd = String.valueOf(request.getOrDefault("jd", ""));
        InputGuard.maxLength(jd, 30_000, "JD");
        if (id == null || jd.isBlank()) {
            throw new BusinessException("\u7b80\u5386 ID \u548c JD \u4e0d\u80fd\u4e3a\u7a7a");
        }
        int maxRounds = Integer.parseInt(String.valueOf(request.getOrDefault("maxRounds", "5")));
        return Result.success(interviewService.create(Long.parseLong(id.toString()), jd, maxRounds));
    }

    @PostMapping("/sessions/{sessionId}/answers")
    public Result<InterviewSession> answer(@PathVariable("sessionId") String sessionId,
                                            @RequestBody Map<String, String> request) {
        InputGuard.maxLength(request.get("answer"), 10_000, "\u9762\u8bd5\u56de\u7b54");
        return Result.success(interviewService.answer(sessionId, request.get("answer")));
    }

    @GetMapping("/sessions/{sessionId}")
    public Result<InterviewSession> get(@PathVariable("sessionId") String sessionId) {
        return Result.success(interviewService.get(sessionId));
    }

    @GetMapping("/sessions/{sessionId}/report")
    public Result<InterviewReport> report(@PathVariable("sessionId") String sessionId) {
        return Result.success(interviewService.report(sessionId));
    }

    @GetMapping("/history")
    public Result<List<InterviewRecord>> history() {
        return Result.success(interviewService.history());
    }

    @GetMapping("/history/{sessionId}")
    public Result<InterviewRecord> historyDetail(@PathVariable("sessionId") String sessionId) {
        return Result.success(interviewService.historyDetail(sessionId));
    }
}
