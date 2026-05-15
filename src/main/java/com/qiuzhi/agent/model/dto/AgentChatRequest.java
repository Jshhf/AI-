package com.qiuzhi.agent.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AgentChatRequest {

    @NotNull(message = "analysisId 不能为空")
    private Long analysisId;

    private Long conversationId;

    @NotBlank(message = "消息不能为空")
    private String message;
}

