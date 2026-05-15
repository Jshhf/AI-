package com.qiuzhi.agent.model.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class JobCreateRequest {

    @NotBlank(message = "岗位标题不能为空")
    private String title;

    private String company;

    @NotBlank(message = "JD 不能为空")
    @Size(min = 40, message = "JD 内容过短，请补充完整职位描述")
    private String jdText;
}

