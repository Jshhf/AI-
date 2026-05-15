package com.qiuzhi.agent.util;

import com.qiuzhi.agent.common.ApiException;
import com.qiuzhi.agent.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtils {

    public CurrentUser getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CurrentUser currentUser)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "请先登录");
        }
        return currentUser;
    }
}

