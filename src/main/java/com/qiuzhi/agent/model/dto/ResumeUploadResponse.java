package com.qiuzhi.agent.model.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumeUploadResponse {

    private Long resumeId;
    private String fileName;
    private String parseStatus;
}

