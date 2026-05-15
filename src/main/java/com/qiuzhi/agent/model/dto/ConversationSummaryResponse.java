package com.qiuzhi.agent.model.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ConversationSummaryResponse {

    private Long id;
    private String title;
    private LocalDateTime updatedAt;
}

