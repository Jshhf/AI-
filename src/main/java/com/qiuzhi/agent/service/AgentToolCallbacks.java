package com.qiuzhi.agent.service;

import com.qiuzhi.agent.security.CurrentUser;
import java.util.List;
import java.util.function.Supplier;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

@Component
public class AgentToolCallbacks {

    private final AgentToolService agentToolService;
    private static final ThreadLocal<CurrentUser> CURRENT_USER = new ThreadLocal<>();

    public AgentToolCallbacks(AgentToolService agentToolService) {
        this.agentToolService = agentToolService;
    }

    public <T> T withCurrentUser(CurrentUser currentUser, Supplier<T> action) {
        CURRENT_USER.set(currentUser);
        try {
            return action.get();
        } finally {
            CURRENT_USER.remove();
        }
    }

    @Tool(name = "score_resume_match", description = "计算简历与岗位 JD 的匹配分、关键词覆盖和能力缺口")
    public String scoreResumeMatch(Long resumeId, Long jobId) {
        var result = agentToolService.scoreResumeMatch(requiredUser(), resumeId, jobId);
        return ((com.qiuzhi.agent.model.dto.MatchReportDto) result.result()).getSummary();
    }

    @Tool(name = "parse_resume_pdf", description = "读取并结构化已经上传的 PDF 简历")
    public String parseResumePdf(Long fileId) {
        ResumeParsingService.ParsedResume resume = agentToolService.loadParsedResume(requiredUser(), fileId);
        return "姓名：" + resume.basicInfo().getOrDefault("name", "未识别")
                + "；技能数：" + resume.skills().size()
                + "；项目数：" + resume.projects().size();
    }

    @Tool(name = "extract_jd_requirements", description = "提取 JD 的关键词、硬性要求、加分项和职责")
    public String extractJdRequirements(String jobText) {
        var requirement = agentToolService.extractRequirements(jobText);
        return "关键词：" + String.join("、", requirement.getKeywords())
                + "；硬性要求：" + String.join("、", requirement.getHardRequirements());
    }

    @Tool(name = "rewrite_project_bullets", description = "将项目经历改写成更贴近目标岗位的表达")
    public String rewriteProjectBullets(Long resumeId, Long jobId, String style) {
        return String.valueOf(agentToolService.rewriteProject(requiredUser(), resumeId, jobId, style).result());
    }

    @Tool(name = "generate_self_intro", description = "生成 1 分钟或 3 分钟自我介绍")
    public String generateSelfIntro(Long resumeId, Long jobId, String duration) {
        return String.valueOf(agentToolService.generateSelfIntro(requiredUser(), resumeId, jobId, duration).result());
    }

    @Tool(name = "generate_interview_questions", description = "基于简历和 JD 生成面试问题")
    public String generateInterviewQuestions(Long resumeId, Long jobId, Integer count) {
        @SuppressWarnings("unchecked")
        List<String> questions = (List<String>) agentToolService.generateInterviewQuestions(requiredUser(), resumeId, jobId, count).result();
        return String.join("；", questions);
    }

    @Tool(name = "summarize_risks", description = "总结简历中的薄弱项和面试风险点")
    public String summarizeRisks(Long resumeId, Long jobId) {
        return String.valueOf(agentToolService.summarizeRisks(requiredUser(), resumeId, jobId).result());
    }

    private CurrentUser requiredUser() {
        CurrentUser currentUser = CURRENT_USER.get();
        if (currentUser == null) {
            throw new IllegalStateException("当前工具调用缺少用户上下文");
        }
        return currentUser;
    }
}
