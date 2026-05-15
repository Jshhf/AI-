package com.qiuzhi.agent.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;
import lombok.Data;

@Data
@TableName("resume_profile")
public class ResumeProfileEntity {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("resume_file_id")
    private Long resumeFileId;

    @TableField("basic_info_json")
    private String basicInfoJson;

    @TableField("education_json")
    private String educationJson;

    @TableField("skills_json")
    private String skillsJson;

    @TableField("projects_json")
    private String projectsJson;

    @TableField("internships_json")
    private String internshipsJson;

    @TableField("certificates_json")
    private String certificatesJson;

    @TableField("updated_at")
    private LocalDateTime updatedAt;
}

