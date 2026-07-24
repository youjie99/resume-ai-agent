package com.resumeai.server.controller;

import com.resumeai.common.dto.AtsScoreResult;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.common.result.Result;
import com.resumeai.server.service.JobMatchService;
import org.springframework.web.bind.annotation.*;
import com.resumeai.server.utils.InputGuard;

@RestController
@RequestMapping("/job")
public class JobMatchController {
    private final JobMatchService jobMatchService;

    public JobMatchController(JobMatchService jobMatchService) {
        this.jobMatchService = jobMatchService;
    }

    @PostMapping("/match")
    public Result<AtsScoreResult> match(@RequestParam("jd") String jd,
                                        @RequestParam("resumeId") Long resumeId) {
        InputGuard.maxLength(jd, 30_000, "JD");
        if (jd == null || jd.isBlank()) {
            throw new BusinessException("岗位描述不能为空");
        }
        return Result.success(jobMatchService.match(jd, resumeId));
    }
}
