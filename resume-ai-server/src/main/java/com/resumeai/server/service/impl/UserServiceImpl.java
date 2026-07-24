package com.resumeai.server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.resumeai.common.exception.BusinessException;
import com.resumeai.server.entity.User;
import com.resumeai.server.mapper.UserMapper;
import com.resumeai.server.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public User register(User user) {
        if (user.getUsername() == null || user.getUsername().isBlank()
                || user.getPassword() == null || user.getPassword().length() < 6) {
            throw new BusinessException("用户名不能为空，密码至少 6 位");
        }
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, user.getUsername()));
        if (count > 0) {
            throw new BusinessException("用户名已存在");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        userMapper.insert(user);
        return user;
    }

    @Override
    public User login(String username, String password) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) return null;
        boolean encoded = user.getPassword().startsWith("$2");
        boolean matches = encoded ? passwordEncoder.matches(password, user.getPassword())
                : password.equals(user.getPassword());
        if (!matches) return null;
        if (!encoded) {
            user.setPassword(passwordEncoder.encode(password));
            userMapper.updateById(user);
        }
        return user;
    }
}
