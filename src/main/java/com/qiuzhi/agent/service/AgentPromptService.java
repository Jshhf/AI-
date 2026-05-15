package com.qiuzhi.agent.service;

import com.qiuzhi.agent.model.dto.AnalysisResponse;
import com.qiuzhi.agent.model.entity.AnalysisReportEntity;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class AgentPromptService {

    public String buildSystemPrompt() {
        return """
                你是一个 AI 求职辅导助手，只能回答简历优化、岗位匹配、面试准备相关问题。
                你必须优先通过工具获取信息，不要脱离简历和 JD 自由发挥。
                你的最终回答必须固定使用下面三段结构：
                结论：
                依据：
                建议：
                如果问题与求职无关，直接拒答，并把用户引导回简历、岗位匹配或面试准备场景。
                """;
    }

    public String buildUserPrompt(AnalysisReportEntity report, AnalysisResponse detail, String userMessage) {
        return """
                当前分析报告：
                - analysisId: %d
                - 匹配分: %d
                - 摘要: %s
                - 命中关键词: %s
                - 缺口: %s
                - 风险: %s
                - 建议: %s

                用户问题：
                %s

                请结合现有报告和需要的工具作答。
                """.formatted(
                report.getId(),
                detail.getScore(),
                detail.getSummary(),
                join(detail.getKeywordMatches()),
                join(detail.getGaps()),
                join(detail.getRisks()),
                join(detail.getSuggestions()),
                userMessage
        );
    }

    private String join(List<String> values) {
        return values == null || values.isEmpty() ? "无" : String.join("；", values);
    }
}
