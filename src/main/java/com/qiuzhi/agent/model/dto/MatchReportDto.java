package com.qiuzhi.agent.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class MatchReportDto {

    private int score;
    private List<String> keywordMatches;
    private List<String> gaps;
    private List<String> highlights;
    private List<String> risks;
    private List<String> suggestions;
    private String summary;
}

