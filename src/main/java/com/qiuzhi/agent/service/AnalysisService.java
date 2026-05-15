package com.qiuzhi.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qiuzhi.agent.common.ApiException;
import com.qiuzhi.agent.mapper.AnalysisReportMapper;
import com.qiuzhi.agent.model.dto.AnalysisResponse;
import com.qiuzhi.agent.model.dto.JobRequirementDto;
import com.qiuzhi.agent.model.dto.MatchReportDto;
import com.qiuzhi.agent.model.entity.AnalysisReportEntity;
import com.qiuzhi.agent.model.entity.JobPostEntity;
import com.qiuzhi.agent.model.entity.ResumeFileEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.util.JsonUtils;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class AnalysisService {

    private final ResumeService resumeService;
    private final JobService jobService;
    private final JobAnalysisService jobAnalysisService;
    private final AnalysisReportMapper analysisReportMapper;
    private final JsonUtils jsonUtils;
    private final StringRedisTemplate stringRedisTemplate;

    public AnalysisService(ResumeService resumeService,
                           JobService jobService,
                           JobAnalysisService jobAnalysisService,
                           AnalysisReportMapper analysisReportMapper,
                           JsonUtils jsonUtils,
                           StringRedisTemplate stringRedisTemplate) {
        this.resumeService = resumeService;
        this.jobService = jobService;
        this.jobAnalysisService = jobAnalysisService;
        this.analysisReportMapper = analysisReportMapper;
        this.jsonUtils = jsonUtils;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public AnalysisResponse run(CurrentUser currentUser, Long resumeId, Long jobId) {
        ResumeFileEntity resumeFile = resumeService.getOwnedResumeFile(currentUser, resumeId);
        JobPostEntity jobPost = jobService.getOwnedJob(currentUser, jobId);
        ResumeParsingService.ParsedResume parsedResume = resumeService.loadParsedResume(resumeId);
        JobRequirementDto requirement = jobService.loadRequirement(jobPost);
        MatchReportDto report = jobAnalysisService.scoreResume(requirement, parsedResume);

        AnalysisReportEntity entity = new AnalysisReportEntity();
        entity.setResumeFileId(resumeFile.getId());
        entity.setJobPostId(jobPost.getId());
        entity.setScore(report.getScore());
        entity.setKeywordMatchesJson(jsonUtils.toJson(report.getKeywordMatches()));
        entity.setGapsJson(jsonUtils.toJson(report.getGaps()));
        entity.setHighlightsJson(jsonUtils.toJson(report.getHighlights()));
        entity.setRisksJson(jsonUtils.toJson(report.getRisks()));
        entity.setSuggestionsJson(jsonUtils.toJson(report.getSuggestions()));
        entity.setSummaryText(report.getSummary());
        entity.setCreatedAt(LocalDateTime.now());
        analysisReportMapper.insert(entity);

        AnalysisResponse response = toResponse(entity, report,
                jobAnalysisService.rewriteProjectBullets(parsedResume, requirement, "backend"),
                jobAnalysisService.generateSelfIntro(parsedResume, requirement, "1分钟"));
        cacheResponse(response);
        return response;
    }

    public AnalysisResponse getDetail(CurrentUser currentUser, Long analysisId) {
        String cacheKey = cacheKey(analysisId);
        String cached = stringRedisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return jsonUtils.readList("[" + cached + "]", new com.fasterxml.jackson.core.type.TypeReference<List<AnalysisResponse>>() {
            }).stream().findFirst().orElseGet(() -> loadAndCache(currentUser, analysisId));
        }
        return loadAndCache(currentUser, analysisId);
    }

    public AnalysisReportEntity getOwnedReport(CurrentUser currentUser, Long analysisId) {
        AnalysisReportEntity report = analysisReportMapper.selectById(analysisId);
        if (report == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "分析报告不存在");
        }
        resumeService.getOwnedResumeFile(currentUser, report.getResumeFileId());
        return report;
    }

    private AnalysisResponse loadAndCache(CurrentUser currentUser, Long analysisId) {
        AnalysisReportEntity report = getOwnedReport(currentUser, analysisId);
        ResumeParsingService.ParsedResume parsedResume = resumeService.loadParsedResume(report.getResumeFileId());
        JobPostEntity jobPost = jobService.getOwnedJob(currentUser, report.getJobPostId());
        JobRequirementDto requirement = jobService.loadRequirement(jobPost);
        MatchReportDto match = MatchReportDto.builder()
                .score(report.getScore())
                .keywordMatches(jsonUtils.toStringList(report.getKeywordMatchesJson()))
                .gaps(jsonUtils.toStringList(report.getGapsJson()))
                .highlights(jsonUtils.toStringList(report.getHighlightsJson()))
                .risks(jsonUtils.toStringList(report.getRisksJson()))
                .suggestions(jsonUtils.toStringList(report.getSuggestionsJson()))
                .summary(report.getSummaryText())
                .build();
        AnalysisResponse response = toResponse(report, match,
                jobAnalysisService.rewriteProjectBullets(parsedResume, requirement, "backend"),
                jobAnalysisService.generateSelfIntro(parsedResume, requirement, "1分钟"));
        cacheResponse(response);
        return response;
    }

    private AnalysisResponse toResponse(AnalysisReportEntity report,
                                        MatchReportDto match,
                                        String rewriteSuggestion,
                                        String selfIntroSuggestion) {
        return AnalysisResponse.builder()
                .analysisId(report.getId())
                .score(match.getScore())
                .summary(match.getSummary())
                .keywordMatches(match.getKeywordMatches())
                .gaps(match.getGaps())
                .highlights(match.getHighlights())
                .risks(match.getRisks())
                .suggestions(match.getSuggestions())
                .projectRewriteSuggestion(rewriteSuggestion)
                .selfIntroSuggestion(selfIntroSuggestion)
                .build();
    }

    private void cacheResponse(AnalysisResponse response) {
        stringRedisTemplate.opsForValue().set(cacheKey(response.getAnalysisId()), jsonUtils.toJson(response), Duration.ofMinutes(10));
    }

    private String cacheKey(Long analysisId) {
        return "qiuzhi:analysis:" + analysisId;
    }
}

