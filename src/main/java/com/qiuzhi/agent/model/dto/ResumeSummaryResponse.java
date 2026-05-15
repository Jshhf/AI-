package com.qiuzhi.agent.model.dto;

import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ResumeSummaryResponse {

    private Long resumeId;
    private String fileName;
    private String parseStatus;
    private String previewUrl;
    private String rawTextPreview;
    private Map<String, Object> basicInfo;
    private List<Map<String, Object>> education;
    private List<String> skills;
    private List<Map<String, Object>> projects;
    private List<Map<String, Object>> internships;
    private List<String> certificates;
}

