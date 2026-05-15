package com.qiuzhi.agent.model.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnalysisRunRequest {

    @NotNull(message = "resumeId 不能为空")
    private Long resumeId;

    @NotNull(message = "jobId 不能为空")
    private Long jobId;
}

