package com.resumeai.server.entity;


import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;


@Data
@TableName("resume_record")
public class ResumeRecord {


    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;


    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;


    @TableField("file_name")
    private String fileName;


    @TableField("resume_content")
    private String resumeContent;


    @TableField("analysis_result")
    private String analysisResult;


}
