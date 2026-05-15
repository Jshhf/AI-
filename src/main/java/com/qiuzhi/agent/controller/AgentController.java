package com.qiuzhi.agent.controller;

import com.qiuzhi.agent.common.ApiResponse;
import com.qiuzhi.agent.model.dto.AgentChatRequest;
import com.qiuzhi.agent.model.dto.ConversationMessageResponse;
import com.qiuzhi.agent.model.dto.ConversationSummaryResponse;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.service.AgentService;
import com.qiuzhi.agent.util.SecurityUtils;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    private final AgentService agentService;
    private final SecurityUtils securityUtils;

    public AgentController(AgentService agentService, SecurityUtils securityUtils) {
        this.agentService = agentService;
        this.securityUtils = securityUtils;
    }

    @PostMapping("/chat/stream")
    public SseEmitter chat(@Valid @RequestBody AgentChatRequest request) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return agentService.chat(currentUser, request);
    }

    @GetMapping("/conversations")
    public ApiResponse<List<ConversationSummaryResponse>> list(@RequestParam Long analysisId) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(agentService.listConversations(currentUser, analysisId));
    }

    @GetMapping("/conversations/{conversationId}/messages")
    public ApiResponse<List<ConversationMessageResponse>> messages(@PathVariable Long conversationId) {
        CurrentUser currentUser = securityUtils.getCurrentUser();
        return ApiResponse.ok(agentService.listMessages(currentUser, conversationId));
    }
}
