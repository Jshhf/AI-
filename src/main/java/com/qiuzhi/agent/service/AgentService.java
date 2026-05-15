package com.qiuzhi.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.qiuzhi.agent.mapper.ConversationMapper;
import com.qiuzhi.agent.mapper.ConversationMessageMapper;
import com.qiuzhi.agent.model.dto.AgentChatRequest;
import com.qiuzhi.agent.model.dto.AnalysisResponse;
import com.qiuzhi.agent.model.dto.ConversationMessageResponse;
import com.qiuzhi.agent.model.dto.ConversationSummaryResponse;
import com.qiuzhi.agent.model.dto.ToolTraceDto;
import com.qiuzhi.agent.model.entity.AnalysisReportEntity;
import com.qiuzhi.agent.model.entity.ConversationEntity;
import com.qiuzhi.agent.model.entity.ConversationMessageEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.util.JsonUtils;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class AgentService {

    private final AnalysisService analysisService;
    private final AgentToolService agentToolService;
    private final ConversationMapper conversationMapper;
    private final ConversationMessageMapper conversationMessageMapper;
    private final JsonUtils jsonUtils;
    private final StringRedisTemplate stringRedisTemplate;
    private final Optional<ChatClient> chatClient;
    private final AgentPromptService agentPromptService;
    private final AgentToolCallbacks agentToolCallbacks;

    public AgentService(AnalysisService analysisService,
                        AgentToolService agentToolService,
                        ConversationMapper conversationMapper,
                        ConversationMessageMapper conversationMessageMapper,
                        JsonUtils jsonUtils,
                        StringRedisTemplate stringRedisTemplate,
                        Optional<ChatClient> chatClient,
                        AgentPromptService agentPromptService,
                        AgentToolCallbacks agentToolCallbacks) {
        this.analysisService = analysisService;
        this.agentToolService = agentToolService;
        this.conversationMapper = conversationMapper;
        this.conversationMessageMapper = conversationMessageMapper;
        this.jsonUtils = jsonUtils;
        this.stringRedisTemplate = stringRedisTemplate;
        this.chatClient = chatClient;
        this.agentPromptService = agentPromptService;
        this.agentToolCallbacks = agentToolCallbacks;
    }

    public SseEmitter chat(CurrentUser currentUser, AgentChatRequest request) {
        AnalysisReportEntity report = analysisService.getOwnedReport(currentUser, request.getAnalysisId());
        ConversationEntity conversation = loadOrCreateConversation(report.getId(), request.getConversationId(), request.getMessage());
        SseEmitter emitter = new SseEmitter(0L);

        Thread worker = new Thread(() -> {
            try {
                processChat(currentUser, report, conversation, request, emitter);
            } catch (Exception exception) {
                try {
                    sendEvent(emitter, "error", jsonUtils.toJson(Map.of(
                            "code", "CHAT_FAILED",
                            "message", "对话处理失败，请稍后重试"
                    )));
                    emitter.complete();
                } catch (IOException ioException) {
                    emitter.completeWithError(ioException);
                }
            }
        });
        worker.setName("agent-chat-" + conversation.getId());
        worker.start();
        return emitter;
    }

    public List<ConversationSummaryResponse> listConversations(CurrentUser currentUser, Long analysisId) {
        analysisService.getOwnedReport(currentUser, analysisId);
        return conversationMapper.selectList(new LambdaQueryWrapper<ConversationEntity>()
                        .eq(ConversationEntity::getAnalysisReportId, analysisId)
                        .orderByDesc(ConversationEntity::getUpdatedAt))
                .stream()
                .map(item -> ConversationSummaryResponse.builder()
                        .id(item.getId())
                        .title(item.getTitle())
                        .updatedAt(item.getUpdatedAt())
                        .build())
                .toList();
    }

    public List<ConversationMessageResponse> listMessages(CurrentUser currentUser, Long conversationId) {
        ConversationEntity conversation = conversationMapper.selectById(conversationId);
        if (conversation == null) {
            return List.of();
        }
        analysisService.getOwnedReport(currentUser, conversation.getAnalysisReportId());
        return conversationMessageMapper.selectList(new LambdaQueryWrapper<ConversationMessageEntity>()
                        .eq(ConversationMessageEntity::getConversationId, conversationId)
                        .orderByAsc(ConversationMessageEntity::getCreatedAt))
                .stream()
                .map(item -> ConversationMessageResponse.builder()
                        .id(item.getId())
                        .role(item.getRole())
                        .content(item.getContent())
                        .toolTrace(jsonUtils.readList(item.getToolTraceJson(), new TypeReference<List<ToolTraceDto>>() {
                        }))
                        .createdAt(item.getCreatedAt())
                        .build())
                .toList();
    }

    private void processChat(CurrentUser currentUser,
                             AnalysisReportEntity report,
                             ConversationEntity conversation,
                             AgentChatRequest request,
                             SseEmitter emitter) throws IOException {
        List<ToolTraceDto> traces = new ArrayList<>();
        String message = request.getMessage();
        String answer;

        if (isIrrelevantQuestion(message)) {
            answer = "结论：当前助手只处理求职相关问题。\n\n依据：你的问题与简历优化、岗位匹配或面试准备无直接关联。\n\n建议：你可以继续提问，例如“我最缺什么”“帮我改写项目经历”或“给我 5 个面试问题”。";
        } else if (chatClient.isPresent()) {
            answer = runModelMode(currentUser, report, message, traces, emitter);
        } else if (containsAny(message, "改写", "润色", "优化", "项目经历")) {
            AgentToolService.ToolResult tool = agentToolService.rewriteProject(
                    currentUser, report.getResumeFileId(), report.getJobPostId(), "backend");
            traces.add(tool.trace());
            emitToolTrace(emitter, tool.trace());
            answer = "结论：可以把项目经历改写得更像后端岗位。\n\n依据：" + tool.result()
                    + "\n\n建议：优先补上技术栈、核心职责、性能优化或缓存设计等后端关键词。";
        } else if (containsAny(message, "自我介绍")) {
            AgentToolService.ToolResult tool = agentToolService.generateSelfIntro(
                    currentUser, report.getResumeFileId(), report.getJobPostId(), "1分钟");
            traces.add(tool.trace());
            emitToolTrace(emitter, tool.trace());
            answer = "结论：可以先用这段 1 分钟自我介绍。\n\n依据：" + tool.result()
                    + "\n\n建议：实际面试时再结合岗位名称和你最强的项目亮点做个性化调整。";
        } else if (containsAny(message, "面试", "追问", "会问", "问题")) {
            AgentToolService.ToolResult tool = agentToolService.generateInterviewQuestions(
                    currentUser, report.getResumeFileId(), report.getJobPostId(), 5);
            traces.add(tool.trace());
            emitToolTrace(emitter, tool.trace());
            @SuppressWarnings("unchecked")
            List<String> questions = (List<String>) tool.result();
            answer = "结论：面试官大概率会围绕项目、缓存和数据库来追问。\n\n依据："
                    + String.join("；", questions)
                    + "\n\n建议：重点准备项目职责、技术取舍、性能优化和异常场景处理。";
        } else {
            AgentToolService.ToolResult scoreTool = agentToolService.scoreResumeMatch(
                    currentUser, report.getResumeFileId(), report.getJobPostId());
            traces.add(scoreTool.trace());
            emitToolTrace(emitter, scoreTool.trace());

            AgentToolService.ToolResult riskTool = agentToolService.summarizeRisks(
                    currentUser, report.getResumeFileId(), report.getJobPostId());
            traces.add(riskTool.trace());
            emitToolTrace(emitter, riskTool.trace());

            answer = "结论：你当前简历和目标 JD 有一定匹配度，但仍有几项关键缺口需要补强。\n\n依据："
                    + riskTool.result()
                    + "\n\n建议：优先强化未命中的岗位关键词，并在项目经历里补充更具体的技术动作和业务结果。";
        }

        saveMessage(conversation.getId(), "user", message, List.of());
        streamAnswer(emitter, answer);
        saveMessage(conversation.getId(), "assistant", answer, traces);
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationMapper.updateById(conversation);
        stringRedisTemplate.opsForValue().set(contextKey(report.getId()), answer, Duration.ofMinutes(30));
        sendEvent(emitter, "done", jsonUtils.toJson(Map.of("conversationId", conversation.getId())));
        emitter.complete();
    }

    private ConversationEntity loadOrCreateConversation(Long analysisId, Long conversationId, String firstQuestion) {
        if (conversationId != null) {
            ConversationEntity existing = conversationMapper.selectById(conversationId);
            if (existing != null && existing.getAnalysisReportId().equals(analysisId)) {
                return existing;
            }
        }
        ConversationEntity entity = new ConversationEntity();
        entity.setAnalysisReportId(analysisId);
        entity.setTitle(firstQuestion.length() > 20 ? firstQuestion.substring(0, 20) : firstQuestion);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());
        conversationMapper.insert(entity);
        return entity;
    }

    private void saveMessage(Long conversationId, String role, String content, List<ToolTraceDto> traces) {
        ConversationMessageEntity entity = new ConversationMessageEntity();
        entity.setConversationId(conversationId);
        entity.setRole(role);
        entity.setContent(content);
        entity.setToolTraceJson(jsonUtils.toJson(traces));
        entity.setCreatedAt(LocalDateTime.now());
        conversationMessageMapper.insert(entity);
    }

    private void emitToolTrace(SseEmitter emitter, ToolTraceDto trace) throws IOException {
        String payload = jsonUtils.toJson(trace);
        sendEvent(emitter, "tool_start", payload);
        sendEvent(emitter, "tool_result", payload);
    }

    private void streamAnswer(SseEmitter emitter, String answer) throws IOException {
        for (String chunk : answer.split("(?<=。)|(?<=\\n)")) {
            if (StringUtils.hasText(chunk)) {
                sendEvent(emitter, "delta", chunk);
            }
        }
    }

    private void sendEvent(SseEmitter emitter, String eventName, String data) throws IOException {
        emitter.send(SseEmitter.event().name(eventName).data(data));
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    private boolean isIrrelevantQuestion(String text) {
        return containsAny(text, "情书", "星座", "八卦", "彩票", "游戏攻略");
    }

    private String contextKey(Long analysisId) {
        return "qiuzhi:conversation:summary:" + analysisId;
    }

    private String runModelMode(CurrentUser currentUser,
                                AnalysisReportEntity report,
                                String message,
                                List<ToolTraceDto> traces,
                                SseEmitter emitter) throws IOException {
        AnalysisResponse detail = analysisService.getDetail(currentUser, report.getId());
        String content = agentToolCallbacks.withCurrentUser(currentUser, () -> chatClient.orElseThrow()
                .prompt()
                .system(agentPromptService.buildSystemPrompt())
                .user(agentPromptService.buildUserPrompt(report, detail, message))
                .tools(agentToolCallbacks)
                .call()
                .content());

        traces.addAll(inferToolTraces(message, report));
        for (ToolTraceDto trace : traces) {
            emitToolTrace(emitter, trace);
        }

        if (!StringUtils.hasText(content)) {
            return "结论：当前模型没有返回有效结果。\n\n依据：本轮工具或模型响应为空。\n\n建议：请稍后重试，或直接使用快捷问题继续发起求职相关追问。";
        }
        return content;
    }

    private List<ToolTraceDto> inferToolTraces(String message, AnalysisReportEntity report) {
        List<ToolTraceDto> traces = new ArrayList<>();
        Long resumeId = report.getResumeFileId();
        Long jobId = report.getJobPostId();
        if (containsAny(message, "改写", "润色", "优化", "项目经历")) {
            traces.add(agentToolService.rewriteProjectTraceOnly(resumeId, jobId, "backend"));
        } else if (containsAny(message, "自我介绍")) {
            traces.add(agentToolService.generateSelfIntroTraceOnly(resumeId, jobId, "1分钟"));
        } else if (containsAny(message, "面试", "追问", "会问", "问题")) {
            traces.add(agentToolService.generateInterviewQuestionsTraceOnly(resumeId, jobId, 5));
        } else {
            traces.add(agentToolService.scoreResumeMatchTraceOnly(resumeId, jobId));
            traces.add(agentToolService.summarizeRisksTraceOnly(resumeId, jobId));
        }
        return traces;
    }
}
