package com.qiuzhi.agent.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ToolTraceDto {

    private String toolName;
    private String argsSummary;
    private String resultSummary;
    private long durationMs;
}

