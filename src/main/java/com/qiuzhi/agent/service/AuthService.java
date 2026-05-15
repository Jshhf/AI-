package com.qiuzhi.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qiuzhi.agent.common.ApiException;
import com.qiuzhi.agent.mapper.UserAccountMapper;
import com.qiuzhi.agent.model.dto.LoginRequest;
import com.qiuzhi.agent.model.dto.LoginResponse;
import com.qiuzhi.agent.model.entity.UserAccountEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.security.JwtTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserAccountMapper userAccountMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthService(UserAccountMapper userAccountMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenService jwtTokenService) {
        this.userAccountMapper = userAccountMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    public LoginResponse login(LoginRequest request) {
        UserAccountEntity user = userAccountMapper.selectOne(new LambdaQueryWrapper<UserAccountEntity>()
                .eq(UserAccountEntity::getUsername, request.getUsername())
                .last("limit 1"));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        CurrentUser currentUser = CurrentUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .build();
        return LoginResponse.builder()
                .userId(user.getId())
                .displayName(user.getDisplayName())
                .token(jwtTokenService.createToken(currentUser))
                .build();
    }
}

