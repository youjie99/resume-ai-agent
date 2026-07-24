package com.resumeai.server.controller;

import com.resumeai.common.exception.BusinessException;
import com.resumeai.common.result.Result;
import com.resumeai.server.entity.User;
import com.resumeai.server.service.UserService;
import com.resumeai.server.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserService userService;
    private final JwtUtil jwtUtil;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody User user) {
        User result = userService.register(user);
        return Result.success(Map.of("id", result.getId(), "username", result.getUsername()));
    }

    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody User user) {
        User result = userService.login(user.getUsername(), user.getPassword());
        if (result == null) {
            throw new BusinessException("用户名或密码错误");
        }
        return Result.success(Map.of("token", jwtUtil.createToken(result.getId())));
    }
}
