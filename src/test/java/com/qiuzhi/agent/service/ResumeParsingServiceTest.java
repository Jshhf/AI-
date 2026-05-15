package com.qiuzhi.agent.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ResumeParsingServiceTest {

    private final ResumeParsingService resumeParsingService = new ResumeParsingService();

    @Test
    void parseChineseSectionsSuccessfully() {
        String text = """
                张三
                13812345678
                test@example.com
                教育经历
                某某大学 计算机科学与技术
                专业技能
                Java、Spring Boot、MySQL、Redis
                项目经历
                AI 求职辅导 Agent
                负责 Spring Boot 后端接口开发
                优化 MySQL 与 Redis 数据访问
                实习经历
                某某科技
                参与接口开发与联调
                证书
                CET-6
                """;

        var parsed = resumeParsingService.parse(text, "resume.pdf");

        assertEquals("张三", parsed.basicInfo().get("name"));
        assertEquals("13812345678", parsed.basicInfo().get("phone"));
        assertEquals("test@example.com", parsed.basicInfo().get("email"));
        assertFalse(parsed.education().isEmpty());
        assertTrue(parsed.skills().contains("Java"));
        assertFalse(parsed.projects().isEmpty());
    }
}
