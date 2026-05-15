package com.qiuzhi.agent.security;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CurrentUser {

    private Long userId;
    private String username;
    private String displayName;
}

