package com.qiuzhi.agent.service;

import com.qiuzhi.agent.model.dto.JobRequirementDto;
import com.qiuzhi.agent.model.dto.MatchReportDto;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class JobAnalysisService {

    private static final List<String> KEYWORDS = List.of(
            "Java", "Spring", "Spring Boot", "MySQL", "Redis", "MyBatis", "SQL", "HTTP", "Linux",
            "Git", "JVM", "微服务", "MQ", "接口开发", "数据结构"
    );

    public JobRequirementDto extractRequirements(String jobText) {
        Set<String> matched = new LinkedHashSet<>();
        String lower = jobText.toLowerCase(Locale.ROOT);
        for (String keyword : KEYWORDS) {
            if (lower.contains(keyword.toLowerCase(Locale.ROOT))) {
                matched.add(keyword);
            }
        }
        List<String> responsibilities = new ArrayList<>();
        for (String line : jobText.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("岗位职责") || trimmed.startsWith("职责") || trimmed.startsWith("-") || trimmed.startsWith("1.")) {
                responsibilities.add(trimmed);
            }
        }
        List<String> hardRequirements = matched.stream().limit(8).toList();
        List<String> bonusPoints = matched.stream().skip(Math.min(4, matched.size())).toList();
        return JobRequirementDto.builder()
                .keywords(new ArrayList<>(matched))
                .hardRequirements(new ArrayList<>(hardRequirements))
                .bonusPoints(new ArrayList<>(bonusPoints))
                .responsibilities(responsibilities)
                .build();
    }

    public MatchReportDto scoreResume(JobRequirementDto requirement,
                                      ResumeParsingService.ParsedResume resume) {
        List<String> skills = resume.skills();
        String joinedSkills = String.join(" ", skills).toLowerCase(Locale.ROOT);
        String joinedProjects = resume.projects().toString().toLowerCase(Locale.ROOT);
        List<String> keywordMatches = new ArrayList<>();
        List<String> gaps = new ArrayList<>();
        for (String keyword : requirement.getKeywords()) {
            String lowerKeyword = keyword.toLowerCase(Locale.ROOT);
            if (joinedSkills.contains(lowerKeyword) || joinedProjects.contains(lowerKeyword)) {
                keywordMatches.add(keyword);
            } else {
                gaps.add(keyword);
            }
        }

        int keywordScore = requirement.getHardRequirements().isEmpty()
                ? 35
                : Math.min(50, (int) Math.round(50.0 * keywordMatches.size() / Math.max(1, requirement.getHardRequirements().size())));
        int projectScore = resume.projects().isEmpty() ? 8 : Math.min(20, 10 + keywordMatches.size());
        int educationScore = resume.education().isEmpty() ? 6 : 15;
        int bonusScore = Math.min(15, Math.max(3, requirement.getBonusPoints().size() * 3));
        int total = Math.min(100, keywordScore + projectScore + educationScore + bonusScore);

        List<String> highlights = new ArrayList<>();
        if (!keywordMatches.isEmpty()) {
            highlights.add("已命中核心技能：" + String.join("、", keywordMatches.stream().limit(5).toList()));
        }
        if (!resume.projects().isEmpty()) {
            Object title = resume.projects().get(0).get("title");
            highlights.add("项目经历可重点突出：" + title);
        }
        if (resume.skills().stream().anyMatch(skill -> skill.contains("Spring") || skill.contains("Redis"))) {
            highlights.add("技术栈与后端岗位方向较匹配");
        }

        List<String> risks = new ArrayList<>();
        if (gaps.isEmpty()) {
            risks.add("整体匹配较好，但仍需准备更具体的项目细节和量化结果");
        } else {
            risks.add("缺少或未突出这些岗位关键词：" + String.join("、", gaps.stream().limit(6).toList()));
        }
        if (resume.projects().size() < 2) {
            risks.add("项目数量偏少，建议在一项核心项目中补充更具体的职责与成果");
        }
        risks.add("项目描述可进一步量化，例如接口性能提升、功能覆盖范围、并发场景处理等");

        List<String> suggestions = new ArrayList<>();
        suggestions.add("在技能区优先补强并前置展示：" + String.join("、", requirement.getHardRequirements().stream().limit(5).toList()));
        suggestions.add("项目描述采用“场景 + 技术 + 动作 + 结果”写法，强化后端关键词命中");
        suggestions.add("提前准备围绕项目、缓存、数据库和接口设计的面试问题");

        String summary = String.format(
                "当前简历与目标岗位的整体匹配度为 %d 分，已覆盖部分核心后端技能，但仍需在 %s 等方向补强，并进一步强化项目成果表达。",
                total,
                gaps.isEmpty() ? "项目量化和面试准备" : String.join("、", gaps.stream().limit(4).toList())
        );

        return MatchReportDto.builder()
                .score(total)
                .keywordMatches(keywordMatches)
                .gaps(gaps)
                .highlights(highlights)
                .risks(risks)
                .suggestions(suggestions)
                .summary(summary)
                .build();
    }

    public String rewriteProjectBullets(ResumeParsingService.ParsedResume resume, JobRequirementDto requirement, String style) {
        String projectTitle = resume.projects().isEmpty()
                ? "你的核心项目"
                : String.valueOf(resume.projects().get(0).get("title"));
        List<String> focus = requirement.getHardRequirements().isEmpty()
                ? List.of("Java", "Spring Boot", "MySQL")
                : requirement.getHardRequirements().stream().limit(3).toList();
        return "建议把“" + projectTitle + "”改写成更贴近后端岗位的表达：负责基于 "
                + String.join("、", focus)
                + " 完成核心业务模块开发，优化接口响应与数据存取流程，并通过缓存、异常处理或结构设计提升系统稳定性和可维护性。";
    }

    public String generateSelfIntro(ResumeParsingService.ParsedResume resume, JobRequirementDto requirement, String duration) {
        String name = String.valueOf(resume.basicInfo().getOrDefault("name", "候选人"));
        List<String> highlights = requirement.getKeywords().stream().limit(4).toList();
        return name + "，你好，我目前主要在准备 Java 后端方向的实习岗位。"
                + "我有一定的 Java、Spring Boot 和数据库项目实践，做过与 "
                + String.join("、", highlights)
                + " 相关的后端功能开发。"
                + "我希望加入能让我继续深入后端工程和业务落地的团队，也已经针对项目细节、缓存设计和接口开发做了系统准备。";
    }

    public List<String> generateInterviewQuestions(ResumeParsingService.ParsedResume resume, JobRequirementDto requirement, int count) {
        List<String> questions = new ArrayList<>();
        questions.add("请你结合简历里的一个项目，介绍一下你负责的后端模块以及技术选型。");
        questions.add("你在项目里是如何使用 MySQL 和 Redis 的？分别解决了什么问题？");
        questions.add("如果接口响应变慢，你会如何排查并优化？");
        questions.add("请解释一下 Spring Boot 中常用的拦截器、过滤器和 AOP 有什么区别。");
        questions.add("简历里提到的项目如果并发量提高，你会如何保证数据一致性和系统稳定性？");
        return questions.stream().limit(Math.max(1, count)).toList();
    }

    public String summarizeRisks(MatchReportDto report) {
        return StringUtils.collectionToDelimitedString(report.getRisks(), "；");
    }
}

