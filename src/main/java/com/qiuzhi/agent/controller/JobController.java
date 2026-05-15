package com.qiuzhi.agent.controller;

import com.qiuzhi.agent.common.ApiResponse;
import com.qiuzhi.agent.model.dto.JobCreateRequest;
import com.qiuzhi.agent.model.dto.JobCreateResponse;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.service.JobService;
import com.qiuzhi.agent.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final SecurityUtils securityUtils;

    public JobController(JobService jobService, SecurityUtils securityUtils) {
        this.jobService = jobService;
        this.securityUtils = securityUtils;
    }

    @PostMapping
    public ApiResponse<JobCreateResponse> create(@Valid @RequestBody JobCreateRequest request) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(jobService.create(currentUser, request));
    }
}

