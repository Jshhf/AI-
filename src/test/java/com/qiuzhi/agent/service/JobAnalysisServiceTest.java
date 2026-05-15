package com.qiuzhi.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JobAnalysisServiceTest {

    private final JobAnalysisService jobAnalysisService = new JobAnalysisService();

    @Test
    void extractKeywordsFromJavaBackendJd() {
        String jd = """
                岗位职责：
                1. 参与 Java 后端接口开发；
                2. 熟悉 Spring Boot、MySQL、Redis、Git；
                岗位要求：
                1. 掌握 SQL、HTTP、JVM、数据结构。
                """;

        var result = jobAnalysisService.extractRequirements(jd);

        assertTrue(result.getKeywords().contains("Java"));
        assertTrue(result.getKeywords().contains("Spring Boot"));
        assertFalse(result.getResponsibilities().isEmpty());
    }

    @Test
    void calculateMatchScore() {
        var requirement = jobAnalysisService.extractRequirements("""
                需要 Java、Spring Boot、MySQL、Redis、Git、SQL
                """);
        var resume = new ResumeParsingService.ParsedResume(
                Map.of("name", "张三"),
                List.of(Map.of("school", "某大学")),
                List.of("Java", "Spring Boot", "MySQL", "Git"),
                List.of(Map.of("title", "求职系统", "bullets", List.of("使用 Java 和 MySQL"))),
                List.of(),
                List.of()
        );

        var report = jobAnalysisService.scoreResume(requirement, resume);

        assertTrue(report.getScore() > 0);
        assertTrue(report.getKeywordMatches().contains("Java"));
        assertTrue(report.getGaps().contains("Redis"));
    }
}
