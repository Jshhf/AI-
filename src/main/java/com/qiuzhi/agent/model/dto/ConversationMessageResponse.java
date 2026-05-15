package com.qiuzhi.agent.model.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConversationMessageResponse {

    private Long id;
    private String role;
    private String content;
    private List<ToolTraceDto> toolTrace;
    private LocalDateTime createdAt;
}

