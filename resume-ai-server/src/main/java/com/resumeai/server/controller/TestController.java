package com.resumeai.server.controller;

import com.resumeai.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test")
public class TestController {
    @GetMapping
    public Result<String> test() {
        return Result.success("resume-ai-agent 启动成功");
    }
}
