package com.qiuzhi.agent.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("analysis_report")
public class AnalysisReportEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("resume_file_id")
    private Long resumeFileId;

    @TableField("job_post_id")
    private Long jobPostId;

    private Integer score;

    @TableField("keyword_matches_json")
    private String keywordMatchesJson;

    @TableField("gaps_json")
    private String gapsJson;

    @TableField("highlights_json")
    private String highlightsJson;

    @TableField("risks_json")
    private String risksJson;

    @TableField("suggestions_json")
    private String suggestionsJson;

    @TableField("summary_text")
    private String summaryText;

    @TableField("created_at")
    private LocalDateTime createdAt;
}

