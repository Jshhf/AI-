package com.qiuzhi.agent.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("job_post")
public class JobPostEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;
    private String title;
    private String company;

    @TableField("jd_text")
    private String jdText;

    @TableField("keywords_json")
    private String keywordsJson;

    @TableField("hard_requirements_json")
    private String hardRequirementsJson;

    @TableField("bonus_points_json")
    private String bonusPointsJson;

    @TableField("responsibilities_json")
    private String responsibilitiesJson;

    @TableField("created_at")
    private LocalDateTime createdAt;
}

