package com.qiuzhi.agent.controller;

import com.qiuzhi.agent.common.ApiResponse;
import com.qiuzhi.agent.model.dto.AnalysisResponse;
import com.qiuzhi.agent.model.dto.AnalysisRunRequest;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.service.AnalysisService;
import com.qiuzhi.agent.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analysis")
public class AnalysisController {

    private final AnalysisService analysisService;
    private final SecurityUtils securityUtils;

    public AnalysisController(AnalysisService analysisService, SecurityUtils securityUtils) {
        this.analysisService = analysisService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/run")
    public ApiResponse<AnalysisResponse> run(@Valid @RequestBody AnalysisRunRequest request) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(analysisService.run(currentUser, request.getResumeId(), request.getJobId()));
    }

    @GetMapping("/{analysisId}")
    public ApiResponse<AnalysisResponse> detail(@PathVariable Long analysisId) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(analysisService.getDetail(currentUser, analysisId));
    }
}

