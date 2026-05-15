package com.qiuzhi.agent.model.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class LoginResponse {

    private Long userId;
    private String displayName;
    private String token;
}

