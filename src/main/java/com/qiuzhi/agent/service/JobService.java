package com.qiuzhi.agent.service;

import com.qiuzhi.agent.common.ApiException;
import com.qiuzhi.agent.mapper.JobPostMapper;
import com.qiuzhi.agent.model.dto.JobCreateRequest;
import com.qiuzhi.agent.model.dto.JobCreateResponse;
import com.qiuzhi.agent.model.dto.JobRequirementDto;
import com.qiuzhi.agent.model.entity.JobPostEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.util.JsonUtils;
import java.time.LocalDateTime;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class JobService {

    private final JobPostMapper jobPostMapper;
    private final JobAnalysisService jobAnalysisService;
    private final JsonUtils jsonUtils;

    public JobService(JobPostMapper jobPostMapper, JobAnalysisService jobAnalysisService, JsonUtils jsonUtils) {
        this.jobPostMapper = jobPostMapper;
        this.jobAnalysisService = jobAnalysisService;
        this.jsonUtils = jsonUtils;
    }

    public JobCreateResponse create(CurrentUser currentUser, JobCreateRequest request) {
        JobRequirementDto requirement = jobAnalysisService.extractRequirements(request.getJdText());
        if (requirement.getKeywords().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "JD 过短或关键信息不足，请补充岗位描述");
        }
        JobPostEntity entity = new JobPostEntity();
        entity.setUserId(currentUser.getUserId());
        entity.setTitle(request.getTitle());
        entity.setCompany(request.getCompany());
        entity.setJdText(request.getJdText());
        entity.setKeywordsJson(jsonUtils.toJson(requirement.getKeywords()));
        entity.setHardRequirementsJson(jsonUtils.toJson(requirement.getHardRequirements()));
        entity.setBonusPointsJson(jsonUtils.toJson(requirement.getBonusPoints()));
        entity.setResponsibilitiesJson(jsonUtils.toJson(requirement.getResponsibilities()));
        entity.setCreatedAt(LocalDateTime.now());
        jobPostMapper.insert(entity);
        return JobCreateResponse.builder()
                .jobId(entity.getId())
                .keywords(requirement.getKeywords())
                .hardRequirements(requirement.getHardRequirements())
                .bonusPoints(requirement.getBonusPoints())
                .responsibilities(requirement.getResponsibilities())
                .build();
    }

    public JobPostEntity getOwnedJob(CurrentUser currentUser, Long jobId) {
        JobPostEntity entity = jobPostMapper.selectById(jobId);
        if (entity == null || !entity.getUserId().equals(currentUser.getUserId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "JD 不存在");
        }
        return entity;
    }

    public JobRequirementDto loadRequirement(JobPostEntity entity) {
        return JobRequirementDto.builder()
                .keywords(jsonUtils.toStringList(entity.getKeywordsJson()))
                .hardRequirements(jsonUtils.toStringList(entity.getHardRequirementsJson()))
                .bonusPoints(jsonUtils.toStringList(entity.getBonusPointsJson()))
                .responsibilities(jsonUtils.toStringList(entity.getResponsibilitiesJson()))
                .build();
    }
}

