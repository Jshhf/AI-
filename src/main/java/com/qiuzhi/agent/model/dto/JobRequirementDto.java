package com.qiuzhi.agent.model.dto;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class JobRequirementDto {

    private List<String> keywords;
    private List<String> hardRequirements;
    private List<String> bonusPoints;
    private List<String> responsibilities;
}

