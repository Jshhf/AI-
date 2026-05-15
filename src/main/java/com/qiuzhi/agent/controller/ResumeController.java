package com.qiuzhi.agent.controller;

import com.qiuzhi.agent.common.ApiResponse;
import com.qiuzhi.agent.model.dto.ResumeSummaryResponse;
import com.qiuzhi.agent.model.dto.ResumeUploadResponse;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.service.ResumeService;
import com.qiuzhi.agent.util.SecurityUtils;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;
    private final SecurityUtils securityUtils;

    public ResumeController(ResumeService resumeService, SecurityUtils securityUtils) {
        this.resumeService = resumeService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/upload")
    public ApiResponse<ResumeUploadResponse> upload(@RequestParam("file") MultipartFile file) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(resumeService.upload(currentUser, file));
    }

    @GetMapping("/{resumeId}")
    public ApiResponse<ResumeSummaryResponse> detail(@PathVariable Long resumeId) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(resumeService.getResumeSummary(currentUser, resumeId));
    }

    @GetMapping("/{resumeId}/preview")
    public ResponseEntity<InputStreamResource> preview(@PathVariable Long resumeId) throws IOException {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        Path path = resumeService.getResumePath(currentUser, resumeId);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=resume.pdf")
                .body(new InputStreamResource(Files.newInputStream(path)));
    }
}

