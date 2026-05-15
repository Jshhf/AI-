package com.qiuzhi.agent.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class ResumeParsingService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("1\\d{10}");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+");
    private static final List<String> SECTION_TITLES = List.of("教育经历", "项目经历", "专业技能", "实习经历", "证书", "获奖");

    public ParsedResume parse(String text, String fileName) {
        String normalized = text.replace("\r", "").trim();
        String name = detectName(normalized, fileName);
        String phone = firstMatch(PHONE_PATTERN, normalized);
        String email = firstMatch(EMAIL_PATTERN, normalized);
        Map<String, String> sections = splitSections(normalized);

        List<Map<String, Object>> education = parseEducation(sections.get("教育经历"));
        List<String> skills = parseSkills(sections.get("专业技能"));
        List<Map<String, Object>> projects = parseBlocks(sections.get("项目经历"));
        List<Map<String, Object>> internships = parseBlocks(sections.get("实习经历"));
        List<String> certificates = parseSimpleLines(sections.get("证书"));
        if (certificates.isEmpty()) {
            certificates = parseSimpleLines(sections.get("获奖"));
        }

        Map<String, Object> basicInfo = new LinkedHashMap<>();
        basicInfo.put("name", name);
        basicInfo.put("phone", phone);
        basicInfo.put("email", email);

        return new ParsedResume(basicInfo, education, skills, projects, internships, certificates);
    }

    private String detectName(String text, String fileName) {
        String firstLine = text.lines().findFirst().orElse(fileName);
        return firstLine.length() > 20 ? fileName.replace(".pdf", "") : firstLine.trim();
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group() : "";
    }

    private Map<String, String> splitSections(String text) {
        Map<String, String> sections = new LinkedHashMap<>();
        for (int i = 0; i < SECTION_TITLES.size(); i++) {
            String title = SECTION_TITLES.get(i);
            int start = text.indexOf(title);
            if (start < 0) {
                continue;
            }
            int contentStart = start + title.length();
            int end = text.length();
            for (int j = i + 1; j < SECTION_TITLES.size(); j++) {
                int nextStart = text.indexOf(SECTION_TITLES.get(j), contentStart);
                if (nextStart >= 0) {
                    end = Math.min(end, nextStart);
                    break;
                }
            }
            sections.put(title, text.substring(contentStart, end).trim());
        }
        return sections;
    }

    private List<Map<String, Object>> parseEducation(String section) {
        if (!StringUtils.hasText(section)) {
            return List.of();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        String[] lines = section.split("\n");
        for (String line : lines) {
            if (!StringUtils.hasText(line)) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("school", line.trim());
            result.add(item);
        }
        return result;
    }

    private List<String> parseSkills(String section) {
        if (!StringUtils.hasText(section)) {
            return List.of();
        }
        String normalized = section.replace("：", ":");
        String[] segments = normalized.split("[,，、;；\\n]");
        List<String> result = new ArrayList<>();
        for (String segment : segments) {
            String skill = segment.trim();
            if (StringUtils.hasText(skill) && skill.length() <= 50) {
                result.add(skill);
            }
        }
        return result;
    }

    private List<Map<String, Object>> parseBlocks(String section) {
        if (!StringUtils.hasText(section)) {
            return List.of();
        }
        List<Map<String, Object>> result = new ArrayList<>();
        String[] blocks = section.split("\n(?=\\S)");
        for (String block : blocks) {
            String content = block.trim();
            if (!StringUtils.hasText(content)) {
                continue;
            }
            String[] lines = content.split("\n");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("title", lines[0].trim());
            List<String> bullets = new ArrayList<>();
            for (int i = 1; i < lines.length; i++) {
                String line = lines[i].trim();
                if (StringUtils.hasText(line)) {
                    bullets.add(line);
                }
            }
            item.put("bullets", bullets);
            result.add(item);
        }
        return result;
    }

    private List<String> parseSimpleLines(String section) {
        if (!StringUtils.hasText(section)) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        for (String line : section.split("\n")) {
            if (StringUtils.hasText(line)) {
                result.add(line.trim());
            }
        }
        return result;
    }

    public record ParsedResume(Map<String, Object> basicInfo,
                               List<Map<String, Object>> education,
                               List<String> skills,
                               List<Map<String, Object>> projects,
                               List<Map<String, Object>> internships,
                               List<String> certificates) {
    }
}
