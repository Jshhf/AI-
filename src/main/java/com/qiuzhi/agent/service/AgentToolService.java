package com.qiuzhi.agent.service;

import com.qiuzhi.agent.model.dto.JobRequirementDto;
import com.qiuzhi.agent.model.dto.MatchReportDto;
import com.qiuzhi.agent.model.dto.ToolTraceDto;
import com.qiuzhi.agent.model.entity.JobPostEntity;
import com.qiuzhi.agent.security.CurrentUser;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AgentToolService {

    private final ResumeService resumeService;
    private final JobService jobService;
    private final JobAnalysisService jobAnalysisService;

    public AgentToolService(ResumeService resumeService,
                            JobService jobService,
                            JobAnalysisService jobAnalysisService) {
        this.resumeService = resumeService;
        this.jobService = jobService;
        this.jobAnalysisService = jobAnalysisService;
    }

    public ToolResult scoreResumeMatch(CurrentUser currentUser, Long resumeId, Long jobId) {
        ResumeParsingService.ParsedResume resume = resumeService.loadParsedResume(resumeId);
        JobPostEntity job = jobService.getOwnedJob(currentUser, jobId);
        JobRequirementDto requirement = jobService.loadRequirement(job);
        MatchReportDto report = jobAnalysisService.scoreResume(requirement, resume);
        return new ToolResult(
                scoreResumeMatchTraceOnly(resumeId, jobId, report),
                report
        );
    }

    public ToolResult rewriteProject(CurrentUser currentUser, Long resumeId, Long jobId, String style) {
        ResumeParsingService.ParsedResume resume = resumeService.loadParsedResume(resumeId);
        JobPostEntity job = jobService.getOwnedJob(currentUser, jobId);
        JobRequirementDto requirement = jobService.loadRequirement(job);
        String result = jobAnalysisService.rewriteProjectBullets(resume, requirement, style);
        return new ToolResult(
                rewriteProjectTraceOnly(resumeId, jobId, style, result),
                result
        );
    }

    public ResumeParsingService.ParsedResume loadParsedResume(CurrentUser currentUser, Long resumeId) {
        resumeService.getOwnedResumeFile(currentUser, resumeId);
        return resumeService.loadParsedResume(resumeId);
    }

    public JobRequirementDto extractRequirements(String jobText) {
        return jobAnalysisService.extractRequirements(jobText);
    }

    public ToolResult generateSelfIntro(CurrentUser currentUser, Long resumeId, Long jobId, String duration) {
        ResumeParsingService.ParsedResume resume = resumeService.loadParsedResume(resumeId);
        JobPostEntity job = jobService.getOwnedJob(currentUser, jobId);
        JobRequirementDto requirement = jobService.loadRequirement(job);
        String result = jobAnalysisService.generateSelfIntro(resume, requirement, duration);
        return new ToolResult(
                generateSelfIntroTraceOnly(resumeId, jobId, duration, result),
                result
        );
    }

    public ToolResult generateInterviewQuestions(CurrentUser currentUser, Long resumeId, Long jobId, int count) {
        ResumeParsingService.ParsedResume resume = resumeService.loadParsedResume(resumeId);
        JobPostEntity job = jobService.getOwnedJob(currentUser, jobId);
        JobRequirementDto requirement = jobService.loadRequirement(job);
        List<String> result = jobAnalysisService.generateInterviewQuestions(resume, requirement, count);
        return new ToolResult(
                generateInterviewQuestionsTraceOnly(resumeId, jobId, count, result),
                result
        );
    }

    public ToolResult summarizeRisks(CurrentUser currentUser, Long resumeId, Long jobId) {
        MatchReportDto report = (MatchReportDto) scoreResumeMatch(currentUser, resumeId, jobId).result();
        String result = jobAnalysisService.summarizeRisks(report);
        return new ToolResult(
                summarizeRisksTraceOnly(resumeId, jobId, result),
                result
        );
    }

    public ToolTraceDto scoreResumeMatchTraceOnly(Long resumeId, Long jobId) {
        return ToolTraceDto.builder()
                .toolName("score_resume_match")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId)
                .resultSummary("已根据简历与 JD 计算匹配分和缺口")
                .durationMs(15)
                .build();
    }

    public ToolTraceDto rewriteProjectTraceOnly(Long resumeId, Long jobId, String style) {
        return ToolTraceDto.builder()
                .toolName("rewrite_project_bullets")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", style=" + style)
                .resultSummary("已生成更贴近后端岗位的项目改写建议")
                .durationMs(10)
                .build();
    }

    public ToolTraceDto generateSelfIntroTraceOnly(Long resumeId, Long jobId, String duration) {
        return ToolTraceDto.builder()
                .toolName("generate_self_intro")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", duration=" + duration)
                .resultSummary("已生成自我介绍建议")
                .durationMs(10)
                .build();
    }

    public ToolTraceDto generateInterviewQuestionsTraceOnly(Long resumeId, Long jobId, int count) {
        return ToolTraceDto.builder()
                .toolName("generate_interview_questions")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", count=" + count)
                .resultSummary("已生成面试问题列表")
                .durationMs(12)
                .build();
    }

    public ToolTraceDto summarizeRisksTraceOnly(Long resumeId, Long jobId) {
        return ToolTraceDto.builder()
                .toolName("summarize_risks")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId)
                .resultSummary("已总结简历风险与面试薄弱项")
                .durationMs(10)
                .build();
    }

    private String shorten(String text) {
        return text.length() <= 60 ? text : text.substring(0, 60) + "...";
    }

    private ToolTraceDto scoreResumeMatchTraceOnly(Long resumeId, Long jobId, MatchReportDto report) {
        return ToolTraceDto.builder()
                .toolName("score_resume_match")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId)
                .resultSummary("得分 " + report.getScore() + "，缺口 " + String.join("、", report.getGaps().stream().limit(4).toList()))
                .durationMs(15)
                .build();
    }

    private ToolTraceDto rewriteProjectTraceOnly(Long resumeId, Long jobId, String style, String result) {
        return ToolTraceDto.builder()
                .toolName("rewrite_project_bullets")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", style=" + style)
                .resultSummary(shorten(result))
                .durationMs(10)
                .build();
    }

    private ToolTraceDto generateSelfIntroTraceOnly(Long resumeId, Long jobId, String duration, String result) {
        return ToolTraceDto.builder()
                .toolName("generate_self_intro")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", duration=" + duration)
                .resultSummary(shorten(result))
                .durationMs(10)
                .build();
    }

    private ToolTraceDto generateInterviewQuestionsTraceOnly(Long resumeId, Long jobId, int count, List<String> result) {
        return ToolTraceDto.builder()
                .toolName("generate_interview_questions")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId + ", count=" + count)
                .resultSummary("生成 " + result.size() + " 个面试问题")
                .durationMs(12)
                .build();
    }

    private ToolTraceDto summarizeRisksTraceOnly(Long resumeId, Long jobId, String result) {
        return ToolTraceDto.builder()
                .toolName("summarize_risks")
                .argsSummary("resumeId=" + resumeId + ", jobId=" + jobId)
                .resultSummary(shorten(result))
                .durationMs(10)
                .build();
    }

    public record ToolResult(ToolTraceDto trace, Object result) {
    }
}
