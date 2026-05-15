package com.qiuzhi.agent.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.qiuzhi.agent.common.ApiException;
import com.qiuzhi.agent.mapper.ResumeFileMapper;
import com.qiuzhi.agent.mapper.ResumeProfileMapper;
import com.qiuzhi.agent.model.dto.ResumeSummaryResponse;
import com.qiuzhi.agent.model.dto.ResumeUploadResponse;
import com.qiuzhi.agent.model.entity.ResumeFileEntity;
import com.qiuzhi.agent.model.entity.ResumeProfileEntity;
import com.qiuzhi.agent.security.CurrentUser;
import com.qiuzhi.agent.util.JsonUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ResumeService {

    private final ResumeFileMapper resumeFileMapper;
    private final ResumeProfileMapper resumeProfileMapper;
    private final ResumeParsingService resumeParsingService;
    private final JsonUtils jsonUtils;
    private final Path storageRoot;

    public ResumeService(ResumeFileMapper resumeFileMapper,
                         ResumeProfileMapper resumeProfileMapper,
                         ResumeParsingService resumeParsingService,
                         JsonUtils jsonUtils,
                         Path storageRoot) {
        this.resumeFileMapper = resumeFileMapper;
        this.resumeProfileMapper = resumeProfileMapper;
        this.resumeParsingService = resumeParsingService;
        this.jsonUtils = jsonUtils;
        this.storageRoot = storageRoot;
    }

    public ResumeUploadResponse upload(CurrentUser currentUser, MultipartFile file) {
        validateFile(file);
        try {
            Files.createDirectories(storageRoot);
            String storedFileName = System.currentTimeMillis() + "-" + file.getOriginalFilename();
            Path targetPath = storageRoot.resolve(storedFileName);
            file.transferTo(targetPath);

            String rawText = extractText(targetPath);
            if (rawText.replaceAll("\\s+", "").length() < 80) {
                Files.deleteIfExists(targetPath);
                throw new ApiException(HttpStatus.BAD_REQUEST, "仅支持文本型 PDF，扫描件暂不支持");
            }

            ResumeParsingService.ParsedResume parsed = resumeParsingService.parse(rawText, file.getOriginalFilename());

            ResumeFileEntity resumeFile = new ResumeFileEntity();
            resumeFile.setUserId(currentUser.getUserId());
            resumeFile.setOriginalName(file.getOriginalFilename());
            resumeFile.setStoredPath(targetPath.toString());
            resumeFile.setContentType(file.getContentType());
            resumeFile.setFileSize(file.getSize());
            resumeFile.setParseStatus("PARSED");
            resumeFile.setRawText(rawText);
            resumeFile.setCreatedAt(LocalDateTime.now());
            resumeFileMapper.insert(resumeFile);

            ResumeProfileEntity profile = new ResumeProfileEntity();
            profile.setResumeFileId(resumeFile.getId());
            profile.setBasicInfoJson(jsonUtils.toJson(parsed.basicInfo()));
            profile.setEducationJson(jsonUtils.toJson(parsed.education()));
            profile.setSkillsJson(jsonUtils.toJson(parsed.skills()));
            profile.setProjectsJson(jsonUtils.toJson(parsed.projects()));
            profile.setInternshipsJson(jsonUtils.toJson(parsed.internships()));
            profile.setCertificatesJson(jsonUtils.toJson(parsed.certificates()));
            profile.setUpdatedAt(LocalDateTime.now());
            resumeProfileMapper.insert(profile);

            return ResumeUploadResponse.builder()
                    .resumeId(resumeFile.getId())
                    .fileName(resumeFile.getOriginalName())
                    .parseStatus(resumeFile.getParseStatus())
                    .build();
        } catch (IOException exception) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "简历上传失败");
        }
    }

    public ResumeSummaryResponse getResumeSummary(CurrentUser currentUser, Long resumeId) {
        ResumeFileEntity resumeFile = getOwnedResumeFile(currentUser, resumeId);
        ResumeProfileEntity profile = resumeProfileMapper.selectOne(new LambdaQueryWrapper<ResumeProfileEntity>()
                .eq(ResumeProfileEntity::getResumeFileId, resumeId)
                .last("limit 1"));
        if (profile == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "未找到结构化简历");
        }
        return ResumeSummaryResponse.builder()
                .resumeId(resumeFile.getId())
                .fileName(resumeFile.getOriginalName())
                .parseStatus(resumeFile.getParseStatus())
                .previewUrl("/api/resumes/" + resumeId + "/preview")
                .rawTextPreview(resumeFile.getRawText().substring(0, Math.min(300, resumeFile.getRawText().length())))
                .basicInfo(jsonUtils.toMap(profile.getBasicInfoJson()))
                .education(jsonUtils.toMapList(profile.getEducationJson()))
                .skills(jsonUtils.toStringList(profile.getSkillsJson()))
                .projects(jsonUtils.toMapList(profile.getProjectsJson()))
                .internships(jsonUtils.toMapList(profile.getInternshipsJson()))
                .certificates(jsonUtils.toStringList(profile.getCertificatesJson()))
                .build();
    }

    public Path getResumePath(CurrentUser currentUser, Long resumeId) {
        ResumeFileEntity resumeFile = getOwnedResumeFile(currentUser, resumeId);
        return Path.of(resumeFile.getStoredPath());
    }

    public ResumeFileEntity getOwnedResumeFile(CurrentUser currentUser, Long resumeId) {
        ResumeFileEntity resumeFile = resumeFileMapper.selectById(resumeId);
        if (resumeFile == null || !resumeFile.getUserId().equals(currentUser.getUserId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "简历不存在");
        }
        return resumeFile;
    }

    public ResumeParsingService.ParsedResume loadParsedResume(Long resumeId) {
        ResumeProfileEntity profile = resumeProfileMapper.selectOne(new LambdaQueryWrapper<ResumeProfileEntity>()
                .eq(ResumeProfileEntity::getResumeFileId, resumeId)
                .last("limit 1"));
        if (profile == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "简历解析结果不存在");
        }
        return new ResumeParsingService.ParsedResume(
                jsonUtils.toMap(profile.getBasicInfoJson()),
                jsonUtils.toMapList(profile.getEducationJson()),
                jsonUtils.toStringList(profile.getSkillsJson()),
                jsonUtils.toMapList(profile.getProjectsJson()),
                jsonUtils.toMapList(profile.getInternshipsJson()),
                jsonUtils.toStringList(profile.getCertificatesJson())
        );
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "请上传 PDF 简历");
        }
        if (!MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(file.getContentType())
                && (file.getOriginalFilename() == null || !file.getOriginalFilename().toLowerCase().endsWith(".pdf"))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "仅支持 PDF 文件");
        }
    }

    private String extractText(Path targetPath) throws IOException {
        try (InputStream inputStream = Files.newInputStream(targetPath);
             PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            return new PDFTextStripper().getText(document);
        }
    }
}

